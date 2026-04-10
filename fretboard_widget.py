"""Fretboard area: nut, frets, strings, scale dots; screen paint + grayscale export."""
from __future__ import annotations

from dataclasses import dataclass

from PySide6.QtCore import QPointF, QRectF, Qt
from PySide6.QtGui import QColor, QFont, QPaintEvent, QPainter, QPen
from PySide6.QtWidgets import QWidget

from note import Note


SCALE_DISPLAY_NAME = "E minor pentatonic"

_SINGLE_INLAY_FRETS: tuple[int, ...] = (3, 5, 7, 9, 15, 17)
_DOUBLE_INLAY_FRETS: tuple[int, ...] = (12,)


@dataclass(frozen=True)
class FretboardPalette:
    bg: QColor
    board_fill: QColor
    board_pen: QColor
    nut: QColor
    nut_edge: QColor
    fret: QColor
    fret_number: QColor
    inlay: QColor
    string: QColor
    dot_root_fill: QColor
    dot_root_edge: QColor
    dot_other_fill: QColor
    dot_other_edge: QColor
    dot_text: QColor


PALETTE_SCREEN = FretboardPalette(
    bg=QColor("#1e1c18"),
    board_fill=QColor("#2a2620"),
    board_pen=QColor("#3d3830"),
    nut=QColor("#fff9f0"),
    nut_edge=QColor("#1c1816"),
    fret=QColor("#8a8580"),
    fret_number=QColor("#9a9590"),
    inlay=QColor("#4a4540"),
    string=QColor("#c8c2b8"),
    dot_root_fill=QColor("#8b4514"),
    dot_root_edge=QColor("#f4c430"),
    dot_other_fill=QColor("#3d4a5c"),
    dot_other_edge=QColor("#94a3b8"),
    dot_text=QColor("#f5f5f4"),
)

# Export: white “wood” so the printer skips that area; only frets, strings, numbers, and dot outlines/text use ink.
_WHITE = QColor("#ffffff")
PALETTE_PRINT_GRAY = FretboardPalette(
    bg=_WHITE,
    board_fill=_WHITE,
    board_pen=_WHITE,
    nut=_WHITE,
    nut_edge=QColor("#000000"),
    fret=QColor("#404040"),
    fret_number=QColor("#1a1a1a"),
    inlay=_WHITE,
    string=QColor("#1a1a1a"),
    dot_root_fill=_WHITE,
    dot_root_edge=QColor("#000000"),
    dot_other_fill=_WHITE,
    dot_other_edge=QColor("#000000"),
    dot_text=QColor("#000000"),
)


def _fret_center_x(x_nut: float, fret_step: float, x_end: float, fret: int) -> float:
    raw = x_nut + ((fret -1 ) + 0.5) * fret_step
    return min(raw, x_end - 8.0)


def paint_fretboard(
        painter: QPainter,
        rect: QRectF,
        fretboard: list[list[Note]],
        highlighted_notes: list[Note],
        *,
        palette: FretboardPalette,
        title: str | None,
        title_color: QColor,

) -> None:
    """Paint fretboard into rect. If title is set, reserve a band at the top for it."""
    w = rect.width()
    h = rect.height()
    if w < 40 or h < 40:
        painter.fillRect(rect, palette.bg)
        return

    painter.fillRect(rect, palette.bg)

    if title:
        title_h = max(48.0, min(h * 0.14, 160.0))
        title_rect = QRectF(rect.left(), rect.top(), w, title_h)
        pt = int(max(18.0, min(w / 28.0, 56.0)))
        painter.setPen(title_color)
        painter.setFont(QFont("Segoe UI", pt, QFont.Weight.Bold))
        painter.drawText(
            title_rect,
            Qt.AlignmentFlag.AlignHCenter | Qt.AlignmentFlag.AlignVCenter,
            title,
        )
        board_top = rect.top() + title_h + 8.0
        board_h = rect.bottom() - board_top - 12.0
    else:
        board_top = rect.top()
        board_h = h

    if board_h < 60:
        return
    #
    margin_x = max(24.0, w * 0.028)
    margin_y_top = max(36.0, board_h * 0.14)
    margin_y_bot = max(14.0, board_h * 0.06)
    nut_w = max(12.0, w * 0.0085)

    x_nut = rect.left() + margin_x + 100
    x_end = rect.right() - margin_x
    if x_end - x_nut < 40:
        return
    #

    if not fretboard:
        return

    num_frets = len(fretboard[0])
    num_strings = len(fretboard)

    fret_step = (x_end - x_nut) / num_frets
    label_pt = int(max(12, min(fret_step * 0.72, 28)))
    label_h = max(18.0, label_pt * 1.3)
    label_above = max(38.0, label_h + 10.0)
    margin_y_top = max(margin_y_top, label_above + 4.0)
    #

    inner_h = board_h - margin_y_top - margin_y_bot
    y_top = board_top + margin_y_top
    y_bot = y_top + inner_h

    if inner_h < 1:
        return

    board = QRectF(x_nut, y_top, x_end - x_nut, inner_h)
    painter.setPen(QPen(palette.board_pen, 1))
    painter.setBrush(palette.board_fill)
    painter.drawRect(board)
    #
    nut_rect = QRectF(x_nut - nut_w, y_top, nut_w, inner_h)
    painter.setPen(Qt.PenStyle.NoPen)
    painter.setBrush(palette.nut)
    painter.drawRect(nut_rect)


    nut_rim_w = max(2, min(int(nut_w * 0.22), 5))
    painter.setPen(QPen(palette.nut_edge, nut_rim_w))
    painter.drawLine(QPointF(x_nut, y_top), QPointF(x_nut, y_bot))
    painter.setPen(QPen(palette.nut_edge, max(1, nut_rim_w - 1)))
    painter.drawLine(QPointF(x_nut - nut_w, y_top), QPointF(x_nut - nut_w, y_bot))


    fret_pen = QPen(palette.fret)
    fret_pen.setWidth(max(1, int(w / 600)))
    painter.setPen(fret_pen)
    painter.setBrush(Qt.BrushStyle.NoBrush)
    for i in range(1, num_frets + 1):
        x = x_nut + i * fret_step
        painter.drawLine(QPointF(x, y_top), QPointF(x, y_bot))

    painter.setPen(palette.fret_number)
    painter.setFont(QFont("Segoe UI", label_pt))
    label_half_w = max(10.0, fret_step * 0.48)
    for i in range(1, num_frets + 1):
        cx = x_nut + (i - 0.5) * fret_step
        painter.drawText(
            QRectF(cx - label_half_w, y_top - label_above, 2 * label_half_w, label_h),
            Qt.AlignmentFlag.AlignHCenter | Qt.AlignmentFlag.AlignBottom,
            str(i),
        )
    #

    ## Draws inlays
    cy = y_top + inner_h / 2
    inlay_r = max(3.5, min(inner_h * 0.035, 6.0))
    painter.setPen(Qt.PenStyle.NoPen)
    painter.setBrush(palette.inlay)
    for fret in _SINGLE_INLAY_FRETS:
        if fret > num_frets:
            continue
        cx = x_nut + (fret - 0.5) * fret_step
        painter.drawEllipse(QRectF(cx - inlay_r, cy - inlay_r, 2 * inlay_r, 2 * inlay_r))
    off = inner_h * 0.12
    for fret in _DOUBLE_INLAY_FRETS:
        if fret > num_frets:
            continue
        cx = x_nut + (fret - 0.5) * fret_step
        for dy in (-off, off):
            painter.drawEllipse(QRectF(cx - inlay_r, cy + dy - inlay_r, 2 * inlay_r, 2 * inlay_r))

    x_string_left = x_nut - nut_w
    for i in range(num_strings):
        t = (i + 0.5) / num_strings
        y = y_top + t * inner_h
        pen_w = max(1, int(1 + i // 2))
        pen = QPen(palette.string)
        pen.setWidth(pen_w)
        pen.setCapStyle(Qt.PenCapStyle.RoundCap)
        painter.setPen(pen)
        painter.drawLine(QPointF(x_string_left, y), QPointF(x_end, y))

    dot_r = max(8.0, min(fret_step * 0.38, inner_h / num_strings * 0.42))
    note_pt = max(8, int(dot_r * 1.05))
    painter.setFont(QFont("Segoe UI", note_pt, QFont.Weight.Bold))
    for string_index in range(len(fretboard)):
        string_spacing = inner_h / num_strings
        y = y_top + (num_strings - (string_index + 0.5)) * string_spacing
        for fret_index, fret in enumerate(fretboard[string_index]):

            if fret not in highlighted_notes:
                continue

            label = fret.to_name()
            cx = _fret_center_x(x_nut, fret_step, x_end, fret_index)
            if fret_index == 0:
                cx = cx - nut_w

            er = QRectF(cx - dot_r, y - dot_r, 2 * dot_r, 2 * dot_r)
            if fret == highlighted_notes[0]:
                fill = palette.dot_root_fill
                edge = palette.dot_root_edge
                edge_w = max(3, int(dot_r / 3.2))
            else:
                fill = palette.dot_other_fill
                edge = palette.dot_other_edge
                edge_w = max(1, int(dot_r / 6))
            painter.setPen(QPen(edge, edge_w))
            painter.setBrush(fill)
            painter.drawEllipse(er)
            painter.setPen(palette.dot_text)
            painter.drawText(er, Qt.AlignmentFlag.AlignCenter, label)


# US Letter landscape @ 300 DPI (11" × 8.5")
_EXPORT_WIDTH = 3300
_EXPORT_HEIGHT = 2550


class StringBoardWidget(QWidget):
    # NUM_STRINGS = 6
    # NUM_FRETS = 18

    def paintEvent(self, event: QPaintEvent) -> None:
        del event
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        paint_fretboard(
            painter,
            QRectF(self.rect()),
            self.fretboard,
            self.highlight_notes,
            palette=PALETTE_SCREEN,
            title=None,
            title_color=QColor("#f5f5f4"),
        )

    # def export_grayscale_landscape_png(self, parent: QWidget | None = None) -> None:
    #     path_str, _ = QFileDialog.getSaveFileName(
    #         parent,
    #         "Save fretboard image",
    #         str(Path.home() / "fretboard.png"),
    #         "PNG image (*.png)",
    #     )
    #     if not path_str:
    #         return
    #
    #     img = QImage(_EXPORT_WIDTH, _EXPORT_HEIGHT, QImage.Format.Format_ARGB32)
    #     img.fill(PALETTE_PRINT_GRAY.bg)
    #     painter = QPainter(img)
    #     painter.setRenderHint(QPainter.RenderHint.Antialiasing)
    #     paint_fretboard(
    #         painter,
    #         QRectF(0, 0, _EXPORT_WIDTH, _EXPORT_HEIGHT),
    #         num_frets=self.NUM_FRETS,
    #         num_strings=self.NUM_STRINGS,
    #         palette=PALETTE_PRINT_GRAY,
    #         title=SCALE_DISPLAY_NAME,
    #         title_color=QColor("#101010"),
    #     )
    #     painter.end()
    #     img.save(path_str)

    def set_fretboard(self, fretboard):
        self.fretboard = fretboard
        self.highlight_notes = []

    def set_highlighted_notes(self, notes):
        self.highlight_notes = notes
        self.root_note = notes[0]
