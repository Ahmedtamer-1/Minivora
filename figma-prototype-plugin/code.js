// Wires every prototype link on the "Website · Prototype" page of the MiniVora file.
// Run it once: Plugins > Development > Minivora · Wire prototype links.
// Running it again is safe: it replaces the click links it set before.

const PAGE_ID = "272:3785";
const F = { A1:"272:3786",A2:"273:431",A3:"272:3823",A4:"272:4010",A5:"272:4128",A6:"272:4171",
  B1:"275:464",B2:"275:578",B3:"276:676",B4:"276:802",B5:"278:811",B6:"278:908",
  C1:"284:854",C2:"284:1178",C3:"284:1515",C4:"284:1822",C5:"284:2079",C6:"284:2364",
  D1:"285:1366",D2:"285:1711",D3:"285:2000",D4:"285:2242",D5:"285:2481",D6:"285:2737",
  E1:"288:1888",E2:"288:2219",E3:"288:2526",E4:"288:2826",E5:"288:3113",E6:"288:3410",
  F1:"289:2347",F2:"289:2636",F3:"289:2930",F4:"289:3214",F5:"289:3455",F6:"289:3773",
  G1:"290:2903",G2:"290:3248",G3:"290:3554",G4:"290:3862",G5:"290:4173",G6:"290:4465",
  H1:"290:4735",H2:"290:5027",H3:"290:5325",H4:"290:5612",H5:"290:5889",H6:"290:6153",
  I1:"292:3837",I2:"292:3895",I3:"292:3964",I4:"292:4073",I5:"292:4178",I6:"292:4279",
  J1:"292:4381",J2:"292:4474",J3:"292:4585",J4:"292:4654",J5:"292:4681",J6:"292:4690" };

// 1) Specific buttons, rows and links: [element id, target screen]
const LINKS = [
  ["272:3814","A3"],["272:3822","A2"],["273:479","A3"],["273:485","A1"],["272:3860","B1"],["272:4036","A5"],
  ["272:4169","A6"],["272:4197","A4"],["272:4196","A4"],
  ["275:484","B2"],["275:489","B2"],["275:491","B3"],["275:619","B3"],["276:746","B4"],["276:859","B5"],["276:846","B2"],
  ["278:885","B6"],["278:823","B2"],["278:939","B1"],["278:935","I5"],
  ["284:1040","C3"],["284:1098","C2"],["284:1356","C1"],["284:1818","C2"],["284:2308","C6"],["284:2548","C3"],["284:2543","C5"],
  ["285:1545","A4"],["285:1535","A4"],["285:2419","A3"],["288:2104","E4"],
  ["292:3888","A3"],["292:3957","A3"],["292:3963","A2"],["292:3894","I1"],["292:4037","B3"],["292:4142","B3"],["292:4361","I5"],
  ["292:4444","J2"],["292:4532","J1"],["292:4549","B3"],["292:4696","A2"]
];
// 2) Left rail on every dashboard screen
const RAIL = { "Rail/Home":"A3","Rail/Products":"A4","Rail/Orders":"C1","Rail/Customers":"C5","Rail/Design":"F6","Rail/Money":"E1","Rail/Settings":"G3" };
// 3) Section tabs (by label)
const TABS = { Overview:"E1",Reports:"E2",Expenses:"E3","Month close":"E4",Budgets:"E5",Ledger:"E6",
  Orders:"C1",Returns:"C4",Products:"A4",Inventory:"D2",Categories:"D3",
  Pages:"F6",Theme:"G1",Media:"G2",Campaigns:"F2",Discounts:"F3","Abandoned checkouts":"F4" };
const MARKETING_TABS = { Overview:"F1",Campaigns:"F2",Discounts:"F3","Abandoned checkouts":"F4" };
// 4) Settings side menu
const SETTINGS = { Account:"G4","Accessibility and display":"G5",Notifications:"G6",General:"G3",
  "Team and roles":"H1",Payments:"H2",Shipping:"H3",Domain:"H4","Activity log":"H5" };
// 5) Customer account menu
const ACCOUNT = { "My orders":"I6", "Sign out":"B1" };

// Two reaction shapes: the full one, and a minimal one used if Figma rejects the first.
const click = dest => ({
  trigger: { type: "ON_CLICK" },
  actions: [{ type: "NODE", destinationId: dest, navigation: "NAVIGATE",
    transition: { type: "DISSOLVE", easing: { type: "EASE_OUT" }, duration: 0.2 } }]
});
const clickPlain = dest => ({
  trigger: { type: "ON_CLICK" },
  actions: [{ type: "NODE", destinationId: dest, navigation: "NAVIGATE", transition: null }]
});
async function setR(node, r) {
  if (typeof node.setReactionsAsync === "function") await node.setReactionsAsync(r);
  else node.reactions = r;
}

let done = 0; const problems = [];
async function link(node, code) {
  const dest = F[code];
  if (!node || !dest) { problems.push((node ? node.name : "missing node") + " → " + code); return; }
  try { await setR(node, [click(dest)]); done++; }
  catch (e1) {
    try { await setR(node, [clickPlain(dest)]); done++; }
    catch (e2) { problems.push(node.name + " → " + code + ": " + (e2 && e2.message || e2)); }
  }
}

async function main() {
  const page = await figma.getNodeByIdAsync(PAGE_ID);
  if (!page) throw new Error('Page "Website · Prototype" not found. Open the MiniVora file first.');
  await figma.setCurrentPageAsync(page);
  figma.notify("Minivora: adding prototype links…", { timeout: 3000 });

  for (const [id, code] of LINKS) await link(await figma.getNodeByIdAsync(id), code);

  for (const [code, id] of Object.entries(F)) {
    const frame = await figma.getNodeByIdAsync(id);
    if (!frame) continue;
    const isMarketing = /^F[1-4]$/.test(code);

    const rail = frame.findOne(n => n.name === "Rail");
    if (rail) for (const item of rail.children) if (RAIL[item.name] && F[RAIL[item.name]] !== id) await link(item, RAIL[item.name]);

    for (const tab of frame.findAll(n => n.name.startsWith("Tab · ") && n.parent && n.parent.name === "Section tabs")) {
      const label = tab.name.replace(/^Tab · (active · )?/, "");
      const target = (isMarketing && MARKETING_TABS[label]) || TABS[label];
      if (target && F[target] !== id) await link(tab, target);
    }

    if (/^(G[3-6]|H[1-5])$/.test(code))
      for (const it of frame.findAll(n => n.name.startsWith("Item · "))) {
        const t = SETTINGS[it.name.slice(7)];
        if (t && F[t] !== id) await link(it, t);
      }

    if (code === "I6")
      for (const it of frame.findAll(n => n.name.startsWith("Nav · "))) { const t = ACCOUNT[it.name.slice(6)]; if (t) await link(it, t); }

    // Storefront header: store name → home, "Shop" → shop, cart → cart
    const header = frame.findOne(n => n.type === "INSTANCE" && n.name === "Store/Header");
    if (header) {
      const texts = header.findAll(n => n.type === "TEXT");
      const shop = texts.find(t => t.characters.trim() === "Shop");
      if (shop && code !== "B2") await link(shop, "B2");
      const name = texts[0]; if (name && code !== "B1") await link(name, "B1");
      const cart = header.findOne(n => /cart|bag/i.test(n.name));
      if (cart && code !== "B4") await link(cart, "B4");
    }
  }

  const markers = await figma.getNodeByIdAsync("279:900");
  if (markers) markers.visible = false;

  if (problems.length) console.log("Minivora skipped:\n" + problems.join("\n"));
  if (done === 0) throw new Error("No links could be added. First problem: " + (problems[0] || "none"));
  figma.closePlugin(`Linked ${done} elements` + (problems.length ? ` · ${problems.length} skipped (see console)` : "") + ". Pink markers hidden.");
}

main().catch(e => {
  console.error(e);
  figma.closePlugin("Minivora plugin error: " + (e && e.message || e));
});
