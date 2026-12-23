package com.veyonex.telemetry.service;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class SseService {

    private final List<SseEmitter> emitters =
            new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {

        SseEmitter emitter =
                new SseEmitter(Long.MAX_VALUE);

        emitters.add(emitter);

        emitter.onCompletion(
                () -> emitters.remove(emitter));

        emitter.onTimeout(
                () -> emitters.remove(emitter));

        emitter.onError(
                ex -> emitters.remove(emitter));

        return emitter;
    }

    public void send(Object data) {

        emitters.removeIf(emitter -> {

            try {

                emitter.send(data);

                return false;

            } catch (IOException ex) {

                return true;
            }
        });
    }

    public void sendEvent(String eventName, Object data) {

        emitters.removeIf(emitter -> {

            try {

                emitter.send(
                        SseEmitter.event()
                                .name(eventName)
                                .data(data)
                );

                return false;

            } catch (IOException ex) {

                return true;
            }
        });
    }
}