package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.model.Session;

public interface SessionRepository {
    void setSession(long chatId, Session state);

    Session getSession(long chatId);

    void clearSession(long chatId);
}
