# test_note.py
import pytest

from accidental import Accidental
from note_name import NoteName
from note import Note


@pytest.mark.parametrize(
    "source, expected_name, expected_accidental",
    [
        ("C", NoteName.C, Accidental.NATURAL),
        ("C#", NoteName.C, Accidental.SHARP),
        ("Db", NoteName.D, Accidental.FLAT),
        ("D", NoteName.D, Accidental.NATURAL),
        ("D#", NoteName.D, Accidental.SHARP),
        ("Eb", NoteName.E, Accidental.FLAT),
        ("E", NoteName.E, Accidental.NATURAL),
        ("F", NoteName.F, Accidental.NATURAL),
        ("F#", NoteName.F, Accidental.SHARP),
        ("Gb", NoteName.G, Accidental.FLAT),
        ("G", NoteName.G, Accidental.NATURAL),
        ("G#", NoteName.G, Accidental.SHARP),
        ("Ab", NoteName.A, Accidental.FLAT),
        ("A", NoteName.A, Accidental.NATURAL),
        ("A#", NoteName.A, Accidental.SHARP),
        ("Bb", NoteName.B, Accidental.FLAT),
        ("B", NoteName.B, Accidental.NATURAL),
    ],
)
def test_note_from_string(source, expected_name, expected_accidental):
    note = Note.from_string(source)
    expected = Note(expected_name, expected_accidental)
    assert note == expected


@pytest.mark.parametrize(
    "bad_input",
    ["", "H", "Q#", "E##", "1", " ", "Cx"],
)
def test_note_from_string_invalid_input(bad_input):
    with pytest.raises((ValueError, KeyError, IndexError)):
        Note.from_string(bad_input)


@pytest.mark.parametrize(
    "source, expected",
    [
        ("G", "G#"),
        ("G#", "A"),
        ("A", "A#"),
        ("A#", "B"),
        ("B", "C"),
        ("B#", "C#"),
        ("C", "C#"),
        ("C#", "D"),
        ("D", "D#"),
        ("D#", "E"),
        ("E", "F"),
        ("F", "F#"),
        ("F#", "G"),
    ],
)
def test_plus_one(source, expected):
    note = Note.from_string(source)
    next_note = note.plus_one()

    assert next_note is not None
    assert next_note == Note.from_string(expected)


def test_plus_one_returns_note_object():
    note = Note.from_string("G")
    next_note = note.plus_one()

    assert isinstance(next_note, Note)


def test_plus_one_does_not_return_none_for_supported_notes():
    for source in ["G", "G#", "A", "A#", "B", "B#", "C", "C#"]:
        assert Note.from_string(source).plus_one() is not None
