package io.github.matts.mercure;

import io.github.matts.mercure.exceptions.HubNotFoundException;
import io.github.matts.mercure.exceptions.PublishRejectedException;
import io.github.matts.mercure.exceptions.UnauthorizedPublisherException;
import io.github.matts.mercure.http.Client;
import io.github.matts.mercure.http.exceptions.ForbiddenException;
import io.github.matts.mercure.http.exceptions.NotFoundException;
import io.github.matts.mercure.http.exceptions.UnauthorizedException;

import java.io.Closeable;
import java.io.IOException;
import java.util.HashMap;
import java.util.UUID;

/**
 * Publishes updates to a Mercure hub. Thread-safe: create one per hub and reuse it, then {@link #close()} it on shutdown;
 * every instance holds its own connection pool.
 */
public class Publisher implements Closeable {

    private final Client httpClient;

    public Publisher(String mercureHub, String mercureToken) {
        this.httpClient = new Client(mercureHub, mercureToken);
    }

    public Publisher(String mercureHub, String mercureToken, int connectTimeoutMs, int socketTimeoutMs) {
        this.httpClient = new Client(mercureHub, mercureToken, connectTimeoutMs, socketTimeoutMs);
    }

    public Publisher(String mercureHub, String mercureToken, int connectTimeoutMs, int socketTimeoutMs, int maxConnections) {
        this.httpClient = new Client(mercureHub, mercureToken, connectTimeoutMs, socketTimeoutMs, maxConnections);
    }

    public Message publish(Message message) throws UnauthorizedPublisherException, PublishRejectedException,
            HubNotFoundException {
        HashMap<String,String> parameters = new HashMap<String, String>();
        parameters.put("data", message.getData());
        parameters.put("topic", message.getTopic());
        parameters.put("id", message.getId().toString());

        if (message.isPrivate()) {
            parameters.put("private", "on");
        }

        if (message.getType() != null && message.getType().isEmpty() == false) {
            parameters.put("type", message.getType());
        }

        try {
            String messageId = this.httpClient.sendRequest(parameters);
            message.setId(UUID.fromString(messageId));

            return message;
        } catch (UnauthorizedException e) {
            throw new UnauthorizedPublisherException(e.getMessage());
        } catch (ForbiddenException e) {
            throw new PublishRejectedException(e.getMessage());
        } catch (NotFoundException e) {
            throw new HubNotFoundException();
        }
    }

    @Override
    public void close() throws IOException {
        httpClient.close();
    }
}
