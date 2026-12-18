package io.github.gamug.evangeliza.ui.reader

/** A verse that flashes once to show where a tap in the list of bookmarks led; [alpha] is 0 to 1. */
class VerseFlash(val verse: Int, val alpha: () -> Float)
