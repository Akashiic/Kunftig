package com.akashic.kunftig.client.suggest;

/** The chat's screen, for the screens made from it that take a key before it does (implemented by a mixin). */
public interface SuggestingScreen {

    /** A key; true when it was for the suggestions. */
    boolean kunftig$suggestionKey(int key);
}
