package com.radiofreederp.nodebbintegration.ranks;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.event.EventSubscription;
import net.luckperms.api.event.node.NodeMutateEvent;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.matcher.NodeMatcher;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.query.QueryOptions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Ranks from LuckPerms, which has the same API on every platform, proxies and
 * mod loaders included. LuckPerms also says when a player's groups change, so
 * the forum hears of it at once instead of at the player's next join.
 *
 * Load this class only once LuckPerms' classes are known to be there: even
 * loading it needs them, on some platforms. {@link GroupSync} checks first.
 */
public final class LuckPermsRanks implements RankProvider {

    private final LuckPerms luckPerms;
    private EventSubscription<NodeMutateEvent> subscription;

    private LuckPermsRanks(LuckPerms luckPerms) {
        this.luckPerms = luckPerms;
    }

    /**
     * Only once LuckPerms' classes are known to be there.
     *
     * @throws IllegalStateException if LuckPerms has not loaded
     */
    public static LuckPermsRanks create() {
        return new LuckPermsRanks(LuckPermsProvider.get());
    }

    /**
     * Calls {@code onChange} with a player's id and name whenever the groups
     * they are in directly change, and, where linked groups count inherited
     * ones, for every member of a group whose parents change and of the
     * groups that inherit it.
     */
    @Override
    public boolean listen(BiConsumer<UUID, String> onChange) {
        close();
        subscription = luckPerms.getEventBus().subscribe(NodeMutateEvent.class, event -> {
            if (groupsOf(event.getDataBefore()).equals(groupsOf(event.getDataAfter()))) return;

            if (event.isUser()) {
                User user = (User) event.getTarget();
                onChange.accept(user.getUniqueId(), user.getUsername());
            } else if (event.isGroup() && GroupSync.countsInherited()) {
                onParentsChange((Group) event.getTarget(), onChange);
            }
        });
        return true;
    }

    // Everyone in the group, or in a group that inherits it, may now inherit
    // other groups.
    private void onParentsChange(Group changed, BiConsumer<UUID, String> onChange) {
        Set<String> affected = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        affected.add(changed.getName());
        for (Group group : luckPerms.getGroupManager().getLoadedGroups()) {
            for (Group parent : group.getInheritedGroups(QueryOptions.nonContextual())) {
                if (parent.getName().equalsIgnoreCase(changed.getName())) affected.add(group.getName());
            }
        }

        List<CompletableFuture<Map<UUID, Collection<InheritanceNode>>>> searches = new ArrayList<>();
        for (String group : affected) searches.add(luckPerms.getUserManager().searchAll(NodeMatcher.key(InheritanceNode.builder(group).build())));

        CompletableFuture.allOf(searches.toArray(new CompletableFuture[0])).thenRun(() -> {
            // Each player once, though they may be in more than one of them.
            Set<UUID> players = new LinkedHashSet<>();
            for (CompletableFuture<Map<UUID, Collection<InheritanceNode>>> search : searches) players.addAll(search.join().keySet());

            for (UUID id : players) {
                luckPerms.getUserManager().lookupUsername(id).thenAccept(name -> {
                    if (name != null) onChange.accept(id, name);
                });
            }
        });
    }

    @Override
    public void close() {
        if (subscription != null) subscription.close();
        subscription = null;
    }

    @Override public String getName() { return "LuckPerms"; }

    @Override
    public List<String> getGroups() {
        List<String> names = new ArrayList<>();
        for (Group group : luckPerms.getGroupManager().getLoadedGroups()) names.add(group.getName());
        return names;
    }

    @Override
    public String getGroupPrefix(String name) {
        Group group = luckPerms.getGroupManager().getGroup(name);
        if (group == null) return null;
        return group.getCachedData().getMetaData().getPrefix();
    }

    @Override
    public int getGroupWeight(String name) {
        Group group = luckPerms.getGroupManager().getGroup(name);
        return group == null ? 0 : group.getWeight().orElse(0);
    }

    @Override
    public List<String> getPlayerGroups(UUID id, String name) {
        User user = luckPerms.getUserManager().getUser(id);
        if (user == null) user = luckPerms.getUserManager().loadUser(id).join();
        return new ArrayList<>(groupsOf(user.getNodes()));
    }

    // In every context, as for a player's own groups.
    @Override
    public List<String> getInheritedPlayerGroups(UUID id, String name) {
        User user = luckPerms.getUserManager().getUser(id);
        if (user == null) user = luckPerms.getUserManager().loadUser(id).join();

        List<String> groups = new ArrayList<>();
        for (Group group : user.getInheritedGroups(QueryOptions.nonContextual())) groups.add(group.getName());
        return groups;
    }

    @Override
    public boolean setPlayerGroup(UUID id, String name, String group, boolean member) {
        if (luckPerms.getGroupManager().getGroup(group) == null) return false;

        luckPerms.getUserManager().modifyUser(id, user -> {
            if (member) {
                user.data().add(InheritanceNode.builder(group).build());
            } else {
                // In every context, not only the global one.
                user.data().clear(NodeType.INHERITANCE.predicate(node -> node.getGroupName().equalsIgnoreCase(group)));
            }
        }).join();

        return true;
    }

    @Override
    public Map<String, List<Member>> getMembers(Collection<String> groups) {
        Map<String, List<Member>> members = new LinkedHashMap<>();

        for (String group : groups) {
            List<Member> list = new ArrayList<>();
            Map<UUID, Collection<InheritanceNode>> found = luckPerms.getUserManager()
                    .searchAll(NodeMatcher.key(InheritanceNode.builder(group).build())).join();

            for (Map.Entry<UUID, Collection<InheritanceNode>> entry : found.entrySet()) {
                boolean granted = false;
                for (InheritanceNode node : entry.getValue()) granted |= node.getValue();
                if (!granted) continue;

                // From LuckPerms' own storage, never from Mojang.
                String name = luckPerms.getUserManager().lookupUsername(entry.getKey()).join();
                if (name != null) list.add(new Member(entry.getKey(), name));
            }

            members.put(group, list);
        }

        return members;
    }

    // The groups these nodes put a player in, directly.
    private static Set<String> groupsOf(Collection<? extends Node> nodes) {
        Set<String> groups = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Node node : nodes) {
            if (node instanceof InheritanceNode && node.getValue() && !node.hasExpired()) {
                groups.add(((InheritanceNode) node).getGroupName());
            }
        }
        return groups;
    }
}
