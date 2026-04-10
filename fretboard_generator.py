from __future__ import annotations

from note import Note


class FretboardGenerator:
    def __init__(self, tunings=None):
        self.string_tunings = tunings

        if tunings is None:
            self.string_tunings = [
                Note.from_string("E"),
                Note.from_string("A"),
                Note.from_string("D"),
                Note.from_string("G"),
                Note.from_string("B"),
                Note.from_string("E"),
            ]
        self.fretboard = []


    def generate_fretboard(self):
        strings = [self.generate_string(18, tuning) for tuning in self.string_tunings]
        return strings

    def generate_string(self, num_frets: int, tuning: Note):
        notes_on_the_string = []
        initial_note = tuning

        notes_on_the_string.append(initial_note)

        for _ in range(num_frets):
            new_note = notes_on_the_string[-1].plus_one()
            notes_on_the_string.append(new_note)

        return notes_on_the_string
