"""Static resource check; run with python -I app/src/test/navigation_layout_check.py."""
from pathlib import Path
import xml.etree.ElementTree as ET

res = Path(__file__).resolve().parents[2] / "src/main/res"
android = "{http://schemas.android.com/apk/res/android}"
app = "{http://schemas.android.com/apk/res-auto}"


def navigation(layout, view_id):
    return next(
        view for view in ET.parse(res / layout).iter()
        if view.get(android + "id") == "@+id/" + view_id
    )


phone = navigation("layout/main_activity.xml", "bottom_nav")
assert phone.get(android + "layout_height") == "wrap_content", "Allow enlarged labels to grow"
assert phone.get(android + "layout_marginStart") == "12dp"
assert phone.get(android + "layout_marginEnd") == "12dp"
assert phone.get(android + "layout_marginBottom") is None, "Safe-area clearance belongs inside measured height"
assert phone.get(android + "paddingTop") == "0dp", "Avoid a second outer frame around native item padding"
assert phone.get(app + "labelVisibilityMode") == "labeled"
assert phone.get(app + "menu") == "@menu/bottom_navigation"

rail = navigation("layout-w720dp/main_activity.xml", "side_nav")
assert rail.get(app + "menu") == phone.get(app + "menu")
assert rail.get(app + "labelVisibilityMode") == "labeled"
assert phone.tag.endswith(".OboroTabBar")
assert ET.parse(res / "layout/main_activity.xml").getroot().get(android + "clipChildren") == "false", "The lifted tab must clear the bar"
for name in ("checkbox", "radio", "tristatebox", "checkedtext"):
    row = navigation("layout/navigation_view_" + name + ".xml", "nav_view_item")
    assert row.get(android + "layout_height") == "wrap_content"
    assert int(row.get(android + "maxLines")) >= 2, "Allow translated option labels to wrap"

recent_menu = ET.parse(res / "menu/recents.xml").getroot()
assert [item.get(android + "id") for item in recent_menu] == ["@+id/action_search", "@+id/action_more"]
for action in ("download_item", "display_item", "settings_item", "incognito_mode_item"):
    navigation("layout/tachi_overflow_layout.xml", action)
assert navigation("layout/library_controller.xml", "category_hopper_frame").get(android + "visibility") == "gone"
sheet = ET.parse(res / "layout/extensions_bottom_sheet.xml").getroot()
assert sheet.get(app + "behavior_peekHeight") == "0dp", "Browse should have only one bottom bar"
shortcut = ET.parse(res / "layout/extension_shortcut.xml").getroot()
assert [v.get(android + "text") for v in shortcut.iter("TextView")] == ["@string/extensions"]
for item in ET.parse(res / "menu/bottom_navigation.xml").iter("item"):
    icon = item.get(android + "icon").split("/")[-1]
    assert ET.parse(res / "drawable" / (icon + ".xml")).getroot().tag == "vector"
print("Navigation resource contracts passed")
