package com.emsi.telemedecine.service;

import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

/** Example Spring-managed service shared by all internal windows. */
@Service
public class DocumentService {

    private final AtomicInteger counter = new AtomicInteger();

    public String nextTitle() {
        return "Document " + counter.incrementAndGet();
    }
}
