"""Static details contract; run with python -I app/src/test/manga_details_layout_check.py."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[3]
res = root / "app/src/main/res"
a = "{http://schemas.android.com/apk/res/android}"
p = "{http://schemas.android.com/apk/res-auto}"
header = ET.parse(res / "layout/manga_header_item.xml").getroot()
ids = {node.get(a + "id", "").split("/")[-1]: node for node in header.iter() if node.get(a + "id")}
assert len(ids) == sum(bool(node.get(a + "id")) for node in header.iter())
for node in header.iter():
    for key, value in node.attrib.items():
        if value.startswith("@id/"):
            assert value[4:] in ids, (key, value)
        if key == p + "constraint_referenced_ids":
            assert all(value in ids for value in value.split(","))
assert ids["start_reading_button"].get(p + "layout_constraintTop_toBottomOf") == "@id/sub_button_scroll"
assert ids["manga_summary_label"].get(p + "layout_constraintTop_toTopOf") == "@id/about_surface"
for name in ("title", "manga_author", "manga_source"):
    assert ids[name].get(a + "layout_height") == "wrap_content"
    assert a + "maxLines" not in ids[name]
for name in ("webview_button", "share_button", "filter_button"):
    assert ids[name].get(a + "layout_width") == "48dp"
    assert ids[name].get(a + "layout_height") == "48dp"
    assert ids[name].get(a + "contentDescription")
# All configurations deliberately inherit the same responsive layout and binding IDs.
assert len(list(res.glob("layout*/manga_header_item.xml"))) == 1
source = (root / "app/src/main/java/eu/kanade/tachiyomi/ui/manga/MangaHeaderHolder.kt").read_text()
def camel(name):
    return re.sub(r"_([a-z])", lambda match: match[1].upper(), name)
binding_ids = {camel(name) for name in ids} | {"root"}
assert set(re.findall(r"(?<!\.)\bbinding\.([a-zA-Z]+)", source)) <= binding_ids
for filename in ("chapter_header_item.xml", "chapters_item.xml"):
    ET.parse(res / "layout" / filename)
print("Details layout contracts passed")
