package com.dota2coach.api.cli;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Grava os relatórios em Markdown que os comandos deixam na pasta docs. */
final class ReportFiles {

    private ReportFiles() {}

    static Path write(Path path, String markdown) {
        Path output = path.toAbsolutePath().normalize();
        try {
            Path parent = output.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(output, markdown, StandardCharsets.UTF_8);
            return output;
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível salvar o arquivo em " + output, e);
        }
    }
}
