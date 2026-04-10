"""Fret Pro — desktop shell (PySide6)."""
from __future__ import annotations

import sys

from PySide6.QtWidgets import (
    QApplication,
    QHBoxLayout,
    QMainWindow,
    QPushButton,
    QVBoxLayout,
    QWidget,
)

from fretboard_generator import FretboardGenerator
from fretboard_widget import StringBoardWidget
from note import Note


class Fret():
    def __init__(self):
        self.note = []
        self.string_tunings = []


class MainWindowController():
    def __init__(self):
        self.window = None
        window = QMainWindow()
        window.setWindowTitle("Fret Pro")
        window.setMinimumSize(880, 320)
        window.resize(1240, 400)

        self.window = window

        self.board = StringBoardWidget()
        print_btn = QPushButton("Print…")
        # print_btn.clicked.connect(lambda: self.board.export_grayscale_landscape_png(window))

        bar = QHBoxLayout()
        bar.addStretch(1)
        bar.addWidget(print_btn)

        shell = QWidget()
        layout = QVBoxLayout(shell)
        layout.setContentsMargins(8, 8, 8, 8)
        layout.addLayout(bar)
        layout.addWidget(self.board, stretch=1)
        window.setCentralWidget(shell)

    def show(self):
        self.window.show()

    def prepare_e_minor_pentatonic_scale(self):
        notes = [Note.from_string(note) for note in ["E", "G", "A", "B", "D"]]
        fretboard = FretboardGenerator().generate_fretboard()

        return fretboard, notes
        pass

    def display_e_minor_pentatonic(self):
        fretboard, notes = self.prepare_e_minor_pentatonic_scale()

        self.board.set_fretboard(fretboard)
        self.board.set_highlighted_notes(notes)




class MainWindowModel():
    def __init__(self):
        pass


def main() -> None:
    app = QApplication(sys.argv)

    mwc = MainWindowController()

    mwc.display_e_minor_pentatonic()

    mwc.show()
    sys.exit(app.exec())


if __name__ == "__main__":
    main()
