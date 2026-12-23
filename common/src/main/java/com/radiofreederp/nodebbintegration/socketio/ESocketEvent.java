package com.radiofreederp.nodebbintegration.socketio;

public interface ESocketEvent {
	String SERVER_STATUS = "status";
	// The partial status of a server behind a proxy that shares its API key.
	String BACKEND_STATUS = "backendStatus";
	String SERVER_PING = "ping";
	String INSTANCE_STOP = "stop";
	String RANKS_WITH_MEMBERS = "ranksWithMembers";
	String LINKED_RANKS = "linkedRanks";
	String PLAYER_RANKS = "playerRanks";
	String FORUM_RANK_MEMBERS = "forumRankMembers";
	String PLAYER_JOIN = "join";
	String PLAYER_QUIT = "quit";
	String PLAYER_CHAT_EVENT = "eventPlayerChat";
}
