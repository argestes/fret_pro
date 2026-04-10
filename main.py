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

from fretboard_widget import StringBoardWidget


def main() -> None:
    app = QApplication(sys.argv)

    window = QMainWindow()
    window.setWindowTitle("Fret Pro")
    window.setMinimumSize(880, 320)
    window.resize(1240, 400)

    board = StringBoardWidget()
    print_btn = QPushButton("Print…")
    print_btn.clicked.connect(lambda: board.export_grayscale_landscape_png(window))

    bar = QHBoxLayout()
    bar.addStretch(1)
    bar.addWidget(print_btn)

    shell = QWidget()
    layout = QVBoxLayout(shell)
    layout.setContentsMargins(8, 8, 8, 8)
    layout.addLayout(bar)
    layout.addWidget(board, stretch=1)

    window.setCentralWidget(shell)
    window.show()

    sys.exit(app.exec())


if __name__ == "__main__":
    main()
