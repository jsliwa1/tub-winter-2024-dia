package de.tub.dia.model;

import de.tub.dia.config.WordDocsLengthConfig;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class Document {

    private final int documentId;
    private final List<String> words;

    public Document(int documentId, String content) {
        if (content.length() > WordDocsLengthConfig.MAX_DOC_LENGTH) {
            throw new RuntimeException("Maximum length exceeded for document " + documentId);
        }

        this.documentId = documentId;
        this.words = Arrays.stream(content.split(" ")).toList();

        this.words.forEach(w -> {
                    if (w.length() > WordDocsLengthConfig.MAX_WORD_LENGTH || w.length() < WordDocsLengthConfig.MIN_WORD_LENGTH)
                        throw new RuntimeException("Incorrect word's length: " + w);
                }
        );
    }

    public int getDocumentId() {
        return this.documentId;
    }

    public List<String> getWords() {
        return this.words;
    }

    @Override
    public int hashCode() {
        return this.words.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Document document = (Document) o;
        return Objects.equals(words, document.words);
    }
}
