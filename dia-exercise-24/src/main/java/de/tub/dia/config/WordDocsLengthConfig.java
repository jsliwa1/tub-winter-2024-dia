package de.tub.dia.config;

public class WordDocsLengthConfig {

    public static int MAX_DOC_LENGTH = 4_194_304;
    public static int MAX_WORD_LENGTH = 31;
    public static int MIN_WORD_LENGTH = 4;
    public static int MAX_QUERY_WORDS = 5;
    public static int MAX_QUERY_LENGTH = (MAX_WORD_LENGTH + 1) * MAX_QUERY_WORDS;

}
