package com.devops.books.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
public class CoverController {

    private static final Map<String, Path> COVERS = Map.of(
            "book1.txt", Path.of("covers/book1.txt"));

    @GetMapping(value = "/api/covers", produces = MediaType.TEXT_PLAIN_VALUE)
    public String cover(@RequestParam String name) throws IOException {
        Path cover = COVERS.get(name);
        if (cover == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return Files.readString(cover);
    }
}