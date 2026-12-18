package com.jetbrains.rider.plugins.ulearnintegration.ui.common

import javax.swing.JScrollPane
import javax.swing.SwingUtilities

/** Возвращает прокрутку на [position] после перестройки содержимого (когда Swing закончит раскладку). */
fun keepScroll(scroll: JScrollPane, position: Int) {
    SwingUtilities.invokeLater { scroll.verticalScrollBar.value = position }
}
