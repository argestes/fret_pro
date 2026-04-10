# test_fretboard_generator.py
import pytest

from fretboard_generator import FretboardGenerator
from note import Note


def test_generate_fretboard_can_be_called_twice_without_accumulating():
    generator = FretboardGenerator()

    first_run = generator.generate_fretboard()
    second_run = generator.generate_fretboard()

    assert len(first_run) == 6
    assert len(second_run) == 6
    assert first_run == second_run

def test_generate_string_starts_at_e():
    generator = FretboardGenerator()
    notes = generator.generate_string()

    assert notes[0] == Note.from_string("E")


def test_generate_string_produces_expected_sequence():
    generator = FretboardGenerator()
    notes = generator.generate_string(12, Note.from_string("E"))

    expected = [
        "E",  # empty string
        "F", "F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", # generated frets
    ]

    assert notes == [Note.from_string(n) for n in expected]


def test_generate_string_all_notes_are_note_objects():
    generator = FretboardGenerator()
    notes = generator.generate_string(4, Note.from_string("E"))

    assert all(isinstance(note, Note) for note in notes)
