from __future__ import annotations

from accidental import Accidental
from note_name import NoteName


class Note():

    NOTES_BY_VALUE: dict[int, tuple[NoteName, Accidental]] = {
        0: (NoteName.C, Accidental.NATURAL),
        1: (NoteName.C, Accidental.SHARP),
        2: (NoteName.D, Accidental.NATURAL),
        3: (NoteName.D, Accidental.SHARP),
        4: (NoteName.E, Accidental.NATURAL),
        5: (NoteName.F, Accidental.NATURAL),
        6: (NoteName.F, Accidental.SHARP),
        7: (NoteName.G, Accidental.NATURAL),
        8: (NoteName.G, Accidental.SHARP),
        9: (NoteName.A, Accidental.NATURAL),
        10: (NoteName.A, Accidental.SHARP),
        11: (NoteName.B, Accidental.NATURAL)
    }


    # C =       0
    # C#/Db =   1
    # D =       2
    # D#/Eb =   3
    # E =       4
    # F =       5
    # F#/Gb =   6
    # G =       7
    # G#/Ab =   8
    # A =       9
    # A#/Bb =   10
    # B =       11

    # note_name = NoteName
    # accidental = Accidental

    @classmethod
    def from_value(cls, note_value: int):

        try:
            note_name, accidental = cls.NOTES_BY_VALUE[note_value % 12]
        except KeyError as exc:
            raise ValueError(f"Should never happen: Invalid note value: {note_value}") from exc

        return cls(note_name, accidental)

    @classmethod
    def from_string(cls, note: str):
        note_name = NoteName[note[0].upper()]
        if len(note) == 1:
            acc = Accidental.NATURAL
        elif len(note) == 2:
            if note[1] == "#":
                acc = Accidental.SHARP
            elif note[1] in ("b", "B"):
                acc = Accidental.FLAT
            else:
                raise ValueError(f"Invalid note: {note}")
        else:
            raise ValueError(f"Invalid note: {note}")

        return cls(note_name, acc)

    def __init__(self, note_name: NoteName, accidentallle: Accidental = Accidental.NATURAL):

        baseval: int = note_name.value
        accval: int = accidentallle.value

        total_val = baseval + accval

        self.note_value = total_val % 12
    def __eq__(self, other):
        if not isinstance(other, Note):
            return NotImplemented
        return (
                self.note_value == other.note_value
        )

    def plus_one(self):
        return Note.from_value(self.note_value + 1)


    def __repr__(self) -> str:
        return f"Note({self.to_name()!r})"

    def __str__(self) -> str:
        return self.to_name()

    def to_name(self):

        mapping = {
            0: "C",
            1: "C#",
            2: "D",
            3: "D#",
            4: "E",
            5: "F",
            6: "F#",
            7: "G",
            8: "G#",
            9: "A",
            10: "A#",
            11: "B"
        }
        return mapping[self.note_value]
