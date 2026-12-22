package com.akashic.kunftig.client.suggest;

/** A text field that can draw its text in colors and a grey rest after it (implemented by a mixin). */
public interface DecoratedField {

    void kunftig$decorate(Decor decor);

    interface Decor {

        /** {@code part} of the text, from {@code offset}, with the format codes to draw it with. */
        String format(String part, int offset);

        /** Drawn in grey after the text when the cursor is at its end; or null. */
        String ghost();
    }
}
