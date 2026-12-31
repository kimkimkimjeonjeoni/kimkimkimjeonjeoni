package com.kimkimkimjeonjeoni.domain.conversation.enums;

public enum ConversationStatus {
	WAITING {
		@Override
		public boolean canTransitTo(ConversationStatus conversationStatus) {
			return (conversationStatus == IN_PROGRESS || conversationStatus == CLOSED);
		}
	},
	IN_PROGRESS {
		@Override
		public boolean canTransitTo(ConversationStatus conversationStatus) {
			return (conversationStatus == WAITING || conversationStatus == CLOSED);
		}
	},
	CLOSED {
		@Override
		public boolean canTransitTo(ConversationStatus conversationStatus) {
			return false;
		}
	};

	public abstract boolean canTransitTo(ConversationStatus conversationStatus);
}
