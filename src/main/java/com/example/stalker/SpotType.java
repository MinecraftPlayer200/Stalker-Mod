package com.example.stalker;

/** One kind of hiding spot, and the animations that belong to it. */
public enum SpotType {
    WINDOW("peek_window", "lean_window"),
    DOOR("peek_door", "retreat"),
    CORNER("lean_corner", "retreat"),
    CRAWL("crawl", "crawl_still"),
    CEILING("hang", "hang"),
    OPEN("idle", "idle");

    public final String hidden;   // while you are not looking
    public final String watched;  // while you are looking

    SpotType(String hidden, String watched) {
        this.hidden = hidden;
        this.watched = watched;
    }
}
