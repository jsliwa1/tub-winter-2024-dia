package de.tub.dia.pubsub.messages;

public class NextWordMessage implements Message {

    public String word;

    public NextWordMessage(String word) {
        this.word = word;
    }
}
