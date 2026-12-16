package cn.wildfirechat.pojos;

import java.util.List;

public class InputGetMessages {
    public String userId;
    public Conversation conversation;
    public List<Integer> contentTypes;
    public long beforeUid;
    public int count;
    public boolean newMsg;

    public InputGetMessages() {
    }

    public InputGetMessages(String userId, Conversation conversation, List<Integer> contentTypes, long beforeUid, int count, boolean newMsg) {
        this.userId = userId;
        this.conversation = conversation;
        this.contentTypes = contentTypes;
        this.beforeUid = beforeUid;
        this.count = count;
        this.newMsg = newMsg;
    }
}
