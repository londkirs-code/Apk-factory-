"""Exercise the exported page in the runner's headless Chrome."""
import json
import subprocess
import tempfile
from pathlib import Path

template = (Path(__file__).parents[1] / "assets" / "standalone.html").read_text()
sample = {"name": "בדיקה", "page": 0, "records": {}, "pages": [
    ["ב.", "2a", ["ראשון", "שני"]], ["ב:", "2b", []]
]}
test = """<script>
document.querySelector('#titles input').click();
document.getElementById('note').value='הערה';
document.getElementById('note').dispatchEvent(new Event('input'));
document.getElementById('next').click();
document.getElementById('prev').click();
HTMLAnchorElement.prototype.click=function(){};
document.getElementById('save').click();
var payload=JSON.parse(document.getElementById('data').textContent);
if(payload.records['2a'].t==='10' && payload.records['2a'].note==='הערה'
   && document.querySelector('#titles input').checked) document.title='PASS';
</script>"""
with tempfile.TemporaryDirectory() as tmp:
    path = Path(tmp) / "test.html"
    path.write_text(template.replace("AMUD_PAYLOAD", json.dumps(sample)).replace("</html>", test + "</html>"))
    result = subprocess.run(["google-chrome", "--headless", "--no-sandbox", "--disable-gpu",
                             "--dump-dom", path.as_uri()], capture_output=True, check=True, timeout=45)
    assert b"<title>PASS</title>" in result.stdout
