package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.ranks.RankProvider;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.entity.living.player.User;
import org.spongepowered.api.service.permission.PermissionService;
import org.spongepowered.api.service.permission.Subject;
import org.spongepowered.api.service.permission.SubjectData;
import org.spongepowered.api.service.permission.SubjectReference;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Ranks through Sponge's permission service, when LuckPerms is not installed:
 * the groups are the "group" subjects, and a player's groups their parents.
 */
final class SpongeRanks implements RankProvider {

    private static PermissionService service() {
        return Sponge.server().serviceProvider().permissionService();
    }

    @Override public String getName() { return "Sponge permissions"; }

    @Override
    public List<String> getGroups() {
        return new ArrayList<>(service().groupSubjects().allIdentifiers().join());
    }

    @Override
    public String getGroupPrefix(String group) {
        Subject subject = service().groupSubjects().loadSubject(group).join();
        return subject.option("prefix").orElse(null);
    }

    private static Subject user(UUID id) {
        return service().userSubjects().loadSubject(id.toString()).join();
    }

    private static List<String> groupsOf(Subject subject) {
        List<String> groups = new ArrayList<>();
        for (SubjectReference parent : subject.subjectData().parents(SubjectData.GLOBAL_CONTEXT)) {
            if (PermissionService.SUBJECTS_GROUP.equals(parent.collectionIdentifier())) groups.add(parent.subjectIdentifier());
        }
        return groups;
    }

    @Override
    public List<String> getPlayerGroups(UUID id, String name) {
        return groupsOf(user(id));
    }

    // The player's groups, their groups' parent groups, and so on.
    @Override
    public List<String> getInheritedPlayerGroups(UUID id, String name) {
        List<String> found = new ArrayList<>();
        Deque<String> next = new ArrayDeque<>(groupsOf(user(id)));

        while (!next.isEmpty()) {
            String group = next.poll();
            if (found.contains(group)) continue;
            found.add(group);
            next.addAll(groupsOf(service().groupSubjects().loadSubject(group).join()));
        }

        return found;
    }

    @Override
    public boolean setPlayerGroup(UUID id, String name, String group, boolean member) {
        SubjectReference parent = service().groupSubjects().newSubjectReference(group);
        SubjectData data = user(id).subjectData();
        return (member ? data.addParent(SubjectData.GLOBAL_CONTEXT, parent) : data.removeParent(SubjectData.GLOBAL_CONTEXT, parent)).join();
    }

    @Override
    public Map<String, List<Member>> getMembers(Collection<String> groups) {
        Map<String, List<Member>> members = new LinkedHashMap<>();
        for (String group : groups) members.put(group, new ArrayList<>());

        Set<String> ids = service().userSubjects().allIdentifiers().join();
        for (String identifier : ids) {
            UUID id;
            try {
                id = UUID.fromString(identifier);
            } catch (IllegalArgumentException e) {
                continue;
            }

            List<String> in = groupsOf(user(id));
            if (in.isEmpty()) continue;

            // From the server's own records, never from Mojang.
            Optional<User> user = Sponge.server().userManager().load(id).join();
            if (!user.isPresent()) continue;

            for (String group : in) {
                List<Member> list = members.get(group);
                if (list != null) list.add(new Member(id, user.get().name()));
            }
        }

        return members;
    }
}
