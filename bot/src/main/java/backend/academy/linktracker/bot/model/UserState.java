package backend.academy.linktracker.bot.model;

public enum UserState {
    IDLE,
    WAITING_FOR_URL, // track
    WAITING_FOR_TAGS, // track
    WAITING_FOR_UNTRACK_URL // untrack
}
