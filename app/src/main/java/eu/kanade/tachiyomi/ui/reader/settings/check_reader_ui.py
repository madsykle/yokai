#!/usr/bin/env python3
"""Run with python3: static reader-sheet contracts, no Android/Gradle required."""
from pathlib import Path
import xml.etree.ElementTree as ET

root = next(p for p in Path(__file__).resolve().parents if (p / "settings.gradle.kts").exists())
layouts = root / "app/src/main/res/layout"
settings = Path(__file__).resolve().parent
A = "{http://schemas.android.com/apk/res/android}"
APP = "{http://schemas.android.com/apk/res-auto}"
files = ("reader_general_layout", "reader_paged_layout", "reader_color_filter", "reader_nav", "reader_chapters_sheet")
for name in files:
    tree = ET.parse(layouts / f"{name}.xml").getroot()
    assert tree.get(A + "theme") == "@style/ThemeOverlay.Reader.Oboro", name
    ids = {node.get(A + "id", "").split("/")[-1] for node in tree.iter() if A + "id" in node.attrib}
    for node in tree.iter():
        for key, value in node.attrib.items():
            if key.startswith(APP) and "constraint" in key and value.startswith("@id/"):
                assert value[4:] in ids, (name, value)
        if node.tag.endswith(("MaterialSpinnerView", "MaterialSwitch", "Slider", "ImageButton", "MaterialButton")):
            assert node.get(A + "layout_height") == "48dp" or node.get(A + "minHeight") == "48dp", (name, node.attrib)
        if node.tag == "ImageButton":
            assert node.get(A + "layout_width") == "48dp", (name, node.attrib)
            assert node.get(A + "contentDescription"), (name, node.attrib)

filters = ET.parse(layouts / "reader_color_filter.xml").getroot()
by_id = {node.get(A + "id", "").split("/")[-1]: node for node in filters.iter()}
for channel in ("red", "green", "blue", "alpha"):
    node = by_id[f"slider_color_filter_{channel}"]
    assert node.get(A + "valueTo") == "255" and node.get(A + "stepSize") == "1"
assert by_id["brightness_slider"].get(A + "valueFrom") == "-75"
assert by_id["brightness_slider"].get(A + "valueTo") == "100"
assert by_id["switch_color_filter"].get(APP + "layout_constraintTop_toBottomOf") == "@id/swipe_down"
for name in ("ReaderGeneralView", "ReaderPagedView", "ReaderFilterView"):
    source = (settings / f"{name}.kt").read_text()
    assert "activity = context.readerActivity()" in source, name
    assert "context as" not in source, name
sheet = (settings / "TabbedReaderSettingsSheet.kt").read_text()
for contract in ("ContextWrapper", "filterIsInstance<ReaderActivity>()", "text.maxLines = Int.MAX_VALUE", "sheetBehavior.peekHeight = 110.dpToPx", "filterView.setWindowBrightness()", "pagedView.needsActivityRecreate"):
    assert contract in sheet, contract
print("Reader UI contracts passed: dark scope, touch targets, constraints, filter ranges, themed activity access and preview behavior.")
