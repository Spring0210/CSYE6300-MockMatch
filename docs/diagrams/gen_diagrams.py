"""Black-and-white UML / ER diagrams for the Milestone 1 and Milestone 2 reports.

    python3 docs/diagrams/gen_diagrams.py     -> docs/diagrams/*.svg
"""
from html import escape
from pathlib import Path

OUT = Path(__file__).parent
CH = 6.6            # approx. width of one 11px monospace character
LINE = 15
MONO = "Menlo, Consolas, 'Courier New', monospace"
SANS = "Arial, Helvetica, sans-serif"
INK = "#000"


class Box:
    def __init__(self, name, x, y, w, stereo=None, attrs=(), methods=(), italic=False, compact=None):
        self.name, self.x, self.y, self.w = name, x, y, w
        self.stereo, self.attrs, self.methods, self.italic = stereo, list(attrs), list(methods), italic
        self.head = 22 + (13 if stereo else 0)
        self.ah = LINE * len(self.attrs) + 7 if self.attrs else 7
        self.mh = LINE * len(self.methods) + 7 if self.methods else (0 if self.attrs else 7)
        self.compact = (not self.attrs and not self.methods) if compact is None else compact
        self.h = self.head if self.compact else self.head + self.ah + self.mh
        need = max([len(s) for s in self.attrs + self.methods] + [len(name) * 1.25]) * CH + 16
        if need > w:
            print(f"WARN {name}: needs {need:.0f}px, has {w}")

    def top(self, f=.5):    return (self.x + self.w * f, self.y)
    def bottom(self, f=.5): return (self.x + self.w * f, self.y + self.h)
    def left(self, f=.5):   return (self.x, self.y + self.h * f)
    def right(self, f=.5):  return (self.x + self.w, self.y + self.h * f)

    def svg(self):
        x, y, w = self.x, self.y, self.w
        o = [f'<rect x="{x}" y="{y}" width="{w}" height="{self.h}" fill="#fff" stroke="{INK}" stroke-width="1.2"/>']
        ty = y + 15
        if self.stereo:
            o.append(f'<text x="{x + w / 2}" y="{ty}" text-anchor="middle" font-family="{SANS}" font-size="11">«{escape(self.stereo)}»</text>')
            ty += 13
        it = ' font-style="italic"' if self.italic else ''
        o.append(f'<text x="{x + w / 2}" y="{ty + 1}" text-anchor="middle" font-family="{SANS}" font-size="13" font-weight="700"{it}>{escape(self.name)}</text>')
        if self.compact:
            return "\n".join(o)
        yy = y + self.head
        o.append(f'<line x1="{x}" y1="{yy}" x2="{x + w}" y2="{yy}" stroke="{INK}" stroke-width=".9"/>')
        for i, a in enumerate(self.attrs):
            o.append(f'<text x="{x + 8}" y="{yy + 14 + i * LINE}" font-family="{MONO}" font-size="11">{escape(a)}</text>')
        yy += self.ah
        if self.mh:
            o.append(f'<line x1="{x}" y1="{yy}" x2="{x + w}" y2="{yy}" stroke="{INK}" stroke-width=".9"/>')
        for i, m in enumerate(self.methods):
            it = ' font-style="italic"' if "{abstract}" in m else ''
            o.append(f'<text x="{x + 8}" y="{yy + 14 + i * LINE}" font-family="{MONO}" font-size="11"{it}>{escape(m)}</text>')
        return "\n".join(o)


DEFS = f"""<defs>
<marker id="tri" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="13" markerHeight="13" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
  <path d="M1,1 L11,6 L1,11 z" fill="#fff" stroke="{INK}" stroke-width="1.1"/></marker>
<marker id="open" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="11" markerHeight="11" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
  <path d="M1,1 L11,6 L1,11" fill="none" stroke="{INK}" stroke-width="1.2"/></marker>
<marker id="diamond" viewBox="0 0 16 10" refX="1" refY="5" markerWidth="16" markerHeight="10" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
  <path d="M1,5 L8,1 L15,5 L8,9 z" fill="#fff" stroke="{INK}" stroke-width="1.1"/></marker>
<marker id="fdiamond" viewBox="0 0 16 10" refX="1" refY="5" markerWidth="16" markerHeight="10" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
  <path d="M1,5 L8,1 L15,5 L8,9 z" fill="{INK}" stroke="{INK}" stroke-width="1.1"/></marker>
<marker id="nest" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto" markerUnits="userSpaceOnUse">
  <circle cx="6" cy="6" r="5" fill="#fff" stroke="{INK}" stroke-width="1.1"/><path d="M6,2 V10 M2,6 H10" stroke="{INK}" stroke-width="1.1"/></marker>
<marker id="solid" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="10" markerHeight="10" orient="auto" markerUnits="userSpaceOnUse">
  <path d="M1,1 L11,6 L1,11 z" fill="{INK}"/></marker>
</defs>"""


def text(x, y, s, anchor="start", size=11, family=SANS, bold=False, italic=False):
    b = ' font-weight="700"' if bold else ''
    i = ' font-style="italic"' if italic else ''
    return f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-family="{family}" font-size="{size}"{b}{i}>{escape(s)}</text>'


def edge(points, kind, label=None, at=None, anchor="start"):
    """kind: gen | real | assoc | aggr | comp | dep | nest | line"""
    d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in points)
    dash = ' stroke-dasharray="5,4"' if kind in ("real", "dep") else ""
    end = {"gen": "tri", "real": "tri", "assoc": "open", "aggr": "open", "comp": "open", "dep": "open",
           "nest": "nest", "line": None}[kind]
    start = {"aggr": ' marker-start="url(#diamond)"', "comp": ' marker-start="url(#fdiamond)"'}.get(kind, "")
    me = f' marker-end="url(#{end})"' if end else ""
    o = [f'<path d="{d}" fill="none" stroke="{INK}" stroke-width="1.1"{dash}{start}{me}/>']
    if label:
        o.append(text(at[0], at[1], label, anchor))
    return "\n".join(o)


def tree(parent, children, kind="gen", bar=None):
    px, py = parent.bottom()
    top = min(c.y for c in children)
    bar = py + (top - py) / 2 if bar is None else bar
    dash = ' stroke-dasharray="5,4"' if kind == "real" else ""
    o = [edge([(px, bar), (px, py)], kind)]
    xs = [c.top()[0] for c in children] + [px]
    o.append(f'<path d="M{min(xs)},{bar} H{max(xs)}" stroke="{INK}" stroke-width="1.1" fill="none"{dash}/>')
    for c in children:
        cx, cy = c.top()
        o.append(f'<path d="M{cx},{bar} V{cy}" stroke="{INK}" stroke-width="1.1" fill="none"{dash}/>')
    return "\n".join(o)


def side_bus(parent, children, bus_x, kind="real"):
    """Children stacked vertically to the right of the parent, joined by a vertical bus."""
    dash = ' stroke-dasharray="5,4"' if kind == "real" else ""
    py = parent.right(.5)[1]
    o = [edge([(bus_x, py), parent.right(.5)], kind)]
    ys = [c.left()[1] for c in children] + [py]
    o.append(f'<path d="M{bus_x},{min(ys)} V{max(ys)}" stroke="{INK}" stroke-width="1.1" fill="none"{dash}/>')
    for c in children:
        o.append(f'<path d="M{bus_x},{c.left()[1]} H{c.x}" stroke="{INK}" stroke-width="1.1" fill="none"{dash}/>')
    return "\n".join(o)


def group(label, boxes, pad=12, top_pad=24):
    x0 = min(b.x for b in boxes) - pad
    y0 = min(b.y for b in boxes) - top_pad
    x1 = max(b.x + b.w for b in boxes) + pad
    y1 = max(b.y + b.h for b in boxes) + pad
    return (f'<rect x="{x0}" y="{y0}" width="{x1 - x0}" height="{y1 - y0}" fill="none" stroke="{INK}" '
            f'stroke-width="1" stroke-dasharray="7,4"/>' + text(x0 + 8, y0 + 16, label, bold=True, italic=True))


def check(boxes):
    bs = list(boxes)
    for i, a in enumerate(bs):
        for b in bs[i + 1:]:
            if not (a.x + a.w + 4 <= b.x or b.x + b.w + 4 <= a.x or a.y + a.h + 4 <= b.y or b.y + b.h + 4 <= a.y):
                print(f"WARN overlap {a.name} / {b.name}")


def svg(w, h, parts):
    return "\n".join([f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">',
                      DEFS, f'<rect width="{w}" height="{h}" fill="#fff"/>'] + parts + ["</svg>"])


# =========================================================================== Figure: domain class diagram
def domain():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b

    user = box("User", 20, 20, 300, stereo="entity",
               attrs=["- id : Long", "- email : String", "- displayName : String", "- passwordHash : String",
                      "- role : Role", "- timezone : String", "- wantsToPractice : Set<Topic>",
                      "- canCoach : Set<Topic>", "- createdAt : Instant"],
               methods=["+ canCoach(topic) : boolean", "+ isAdmin() : boolean", "+ updateProfile(...)"])
    inv = box("Invitation", 470, 20, 330, stereo="entity",
              attrs=["- id : Long", "- sender : User", "- receiver : User", "- topic : Topic",
                     "- startTime : Instant", "- endTime : Instant", "- message : String",
                     "- status : InvitationStatus", "- meetingLink : String", "- statusNote : String",
                     "- version : Long"],
              methods=["+ accept / decline / cancel(...)", "+ updateMeetingLink(...)", "+ advanceClock(now) : boolean",
                       "+ allowedActions(viewerId) : Set", "+ builder() : Builder"])
    slot = box("AvailabilitySlot", 20, 330, 300, stereo="entity",
               attrs=["- id : Long", "- user : User", "- startTime : Instant"], methods=["+ getEndTime() : Instant"])
    tok = box("AuthToken", 20, 470, 300, stereo="entity",
              attrs=["- token : String", "- user : User", "- expiresAt : Instant"])
    role = box("Role", 470, 375, 100, stereo="enum", attrs=["USER", "ADMIN"], compact=False)
    topic = box("Topic", 585, 375, 100, stereo="enum", attrs=["ALGORITHM", "OOD", "BQ"], compact=False)
    st = box("InvitationStatus", 470, 480, 215, stereo="enum",
             attrs=["PENDING, CONFIRMED,", "DECLINED, CANCELLED,", "EXPIRED, COMPLETED"], compact=False)
    for b in (role, topic, st):
        b.mh = 0; b.h = b.head + b.ah
    check(B.values())
    P = []
    # Invitation -> User (sender, receiver)
    P.append(edge([inv.left(.12), (user.x + user.w, inv.left(.12)[1])], "assoc"))
    P.append(text(330, inv.left(.12)[1] - 6, "sender  1"))
    P.append(text(440, inv.left(.12)[1] - 6, "*", "end"))
    P.append(edge([inv.left(.30), (user.x + user.w, inv.left(.30)[1])], "assoc"))
    P.append(text(330, inv.left(.30)[1] - 6, "receiver  1"))
    P.append(text(440, inv.left(.30)[1] - 6, "*", "end"))
    # Slot -> User, Token -> User
    P.append(edge([slot.top(.5), user.bottom(.5)], "assoc"))
    P.append(text(178, user.y + user.h + 16, "1"))
    P.append(text(178, slot.y - 6, "*"))
    P.append(edge([tok.left(.5), (8, tok.left(.5)[1]), (8, user.left(.5)[1]), user.left(.5)], "assoc"))
    P.append(text(11, tok.left(.5)[1] - 4, "*"))
    P.append(text(11, user.left(.5)[1] - 4, "1"))
    # enum usage
    P.append(edge([(inv.x + inv.w * .5, inv.y + inv.h), topic.top(.5)], "dep"))
    P.append(edge([(inv.x + inv.w * .9, inv.y + inv.h), (inv.x + inv.w * .9, st.y + 20), (st.x + st.w, st.y + 20)], "dep"))
    P.append(edge([(user.x + user.w, user.y + user.h - 30), (420, user.y + user.h - 30), (420, role.y + 20), (role.x, role.y + 20)], "dep"))
    P.append(text(330, user.y + user.h - 36, "«uses»"))
    P.append(text(550, inv.y + inv.h + 20, "«uses»"))
    W, H = 820, max(b.y + b.h for b in B.values()) + 20
    return svg(W, H, P + [b.svg() for b in B.values()])


# =========================================================================== Figure: ER diagram
class Table:
    def __init__(self, name, x, y, w, cols):
        self.name, self.x, self.y, self.w, self.cols = name, x, y, w, cols
        self.h = 24 + 16 * len(cols) + 6

    def top(self, f=.5):    return (self.x + self.w * f, self.y)
    def bottom(self, f=.5): return (self.x + self.w * f, self.y + self.h)
    def left(self, f=.5):   return (self.x, self.y + self.h * f)
    def right(self, f=.5):  return (self.x + self.w, self.y + self.h * f)
    def row(self, i):       return self.y + 24 + 16 * i + 11

    def svg(self):
        o = [f'<rect x="{self.x}" y="{self.y}" width="{self.w}" height="{self.h}" fill="#fff" stroke="{INK}" stroke-width="1.2"/>',
             text(self.x + self.w / 2, self.y + 16, self.name, "middle", 13, bold=True),
             f'<line x1="{self.x}" y1="{self.y + 24}" x2="{self.x + self.w}" y2="{self.y + 24}" stroke="{INK}"/>']
        for i, (key, col, typ) in enumerate(self.cols):
            y = self.row(i) + 4
            o.append(text(self.x + 8, y, key, size=10.5, bold=True))
            under = ' text-decoration="underline"' if key == "PK" else ''
            o.append(f'<text x="{self.x + 38}" y="{y}" font-family="{MONO}" font-size="11"{under}>{escape(col)}</text>')
            o.append(f'<text x="{self.x + self.w - 8}" y="{y}" text-anchor="end" font-family="{MONO}" font-size="10.5">{escape(typ)}</text>')
        return "\n".join(o)


def crow(points, one_end_label="1", many_end_label="N", one_at=None, many_at=None):
    """Relationship line; labels placed explicitly (1 near the parent table, N near the child)."""
    d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in points)
    o = [f'<path d="{d}" fill="none" stroke="{INK}" stroke-width="1.2"/>']
    o.append(text(one_at[0], one_at[1], one_end_label, bold=True))
    o.append(text(many_at[0], many_at[1], many_end_label, bold=True))
    return "\n".join(o)


def er():
    users = Table("users", 300, 20, 260, [("PK", "id", "BIGINT"), ("UK", "email", "VARCHAR(120)"),
                                          ("", "display_name", "VARCHAR(60)"), ("", "password_hash", "VARCHAR(100)"),
                                          ("", "role", "VARCHAR(10)"), ("", "timezone", "VARCHAR(50)"),
                                          ("", "created_at", "DATETIME")])
    prac = Table("user_practice_topics", 20, 20, 230, [("FK", "user_id", "BIGINT"), ("", "topic", "VARCHAR(20)")])
    coach = Table("user_coach_topics", 20, 110, 230, [("FK", "user_id", "BIGINT"), ("", "topic", "VARCHAR(20)")])
    tokens = Table("auth_tokens", 20, 230, 230, [("PK", "token", "VARCHAR(64)"), ("FK", "user_id", "BIGINT"),
                                                 ("", "expires_at", "DATETIME")])
    slots = Table("availability_slots", 610, 20, 250, [("PK", "id", "BIGINT"), ("FK", "user_id", "BIGINT"),
                                                       ("", "start_time", "DATETIME")])
    inv = Table("invitations", 300, 260, 260, [("PK", "id", "BIGINT"), ("FK", "sender_id", "BIGINT"),
                                               ("FK", "receiver_id", "BIGINT"), ("", "topic", "VARCHAR(20)"),
                                               ("", "start_time", "DATETIME"), ("", "end_time", "DATETIME"),
                                               ("", "message", "VARCHAR(500)"), ("", "status", "VARCHAR(20)"),
                                               ("", "meeting_link", "VARCHAR(500)"), ("", "status_note", "VARCHAR(255)"),
                                               ("", "created_at", "DATETIME"), ("", "updated_at", "DATETIME"),
                                               ("", "version", "BIGINT")])
    P = []
    P.append(crow([(prac.x + prac.w, prac.row(0)), (users.x, prac.row(0))], one_at=(286, prac.row(0) - 4),
                  many_at=(254, prac.row(0) - 4)))
    P.append(crow([(coach.x + coach.w, coach.row(0)), (275, coach.row(0)), (275, users.row(0) + 18), (users.x, users.row(0) + 18)],
                  one_at=(286, users.row(0) + 14), many_at=(254, coach.row(0) - 4)))
    P.append(crow([(tokens.x + tokens.w, tokens.row(1)), (275, tokens.row(1)), (275, users.y + users.h - 14), (users.x, users.y + users.h - 14)],
                  one_at=(286, users.y + users.h - 18), many_at=(254, tokens.row(1) - 4)))
    P.append(crow([(users.x + users.w, slots.row(1)), (slots.x, slots.row(1))], one_at=(566, slots.row(1) - 4),
                  many_at=(594, slots.row(1) - 4)))
    P.append(crow([(users.x + users.w * .35, users.y + users.h), (users.x + users.w * .35, inv.y)],
                  "1", "N  (sender_id)", one_at=(users.x + users.w * .35 + 6, users.y + users.h + 14),
                  many_at=(users.x + users.w * .35 + 6, inv.y - 6)))
    P.append(crow([(users.x + users.w, users.y + users.h - 20), (590, users.y + users.h - 20), (590, inv.row(2)), (inv.x + inv.w, inv.row(2))],
                  "1", "N  (receiver_id)", one_at=(566, users.y + users.h - 24), many_at=(597, inv.row(2) + 4)))
    notes = [text(610, 150, "Unique (user_id, start_time)", size=11, italic=True),
             text(610, 166, "Indexes: invitations(sender_id),", size=11, italic=True),
             text(610, 182, "(receiver_id), (status, start_time)", size=11, italic=True),
             text(610, 198, "All times stored in UTC.", size=11, italic=True)]
    H = inv.y + inv.h + 20
    return svg(880, H, P + notes + [t.svg() for t in (users, prac, coach, tokens, slots, inv)])


# =========================================================================== Figure: state machine
def statechart():
    W, H = 900, 300
    P = []
    nodes = {"PENDING": (110, 60, 150), "CONFIRMED": (420, 60, 150), "COMPLETED": (720, 60, 150),
             "DECLINED": (40, 210, 150), "CANCELLED": (420, 210, 150), "EXPIRED": (230, 210, 150)}
    h = 42
    for name, (x, y, w) in nodes.items():
        P.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="20" fill="#fff" stroke="{INK}" stroke-width="1.4"/>')
        P.append(text(x + w / 2, y + 26, name, "middle", 13, bold=True))

    def arrow(pts, label=None, at=None, anchor="middle"):
        d = "M" + " L".join(f"{a},{b}" for a, b in pts)
        P.append(f'<path d="{d}" fill="none" stroke="{INK}" stroke-width="1.3" marker-end="url(#solid)"/>')
        if label:
            P.append(text(at[0], at[1], label, anchor, 11, MONO))

    P.append(f'<circle cx="40" cy="81" r="9" fill="{INK}"/>')
    arrow([(49, 81), (110, 81)], "create", (80, 72))
    arrow([(260, 81), (420, 81)], "accept [receiver]", (340, 72))
    arrow([(570, 81), (720, 81)], "[end time passed]", (645, 72))
    arrow([(150, 102), (150, 150), (115, 150), (115, 210)], "decline [receiver]", (122, 190), "start")
    arrow([(205, 102), (205, 160), (305, 160), (305, 210)], "[start time passed]", (312, 190), "start")
    arrow([(240, 102), (240, 130), (470, 130), (470, 210)], "withdraw [sender] / slot taken", (300, 125), "start")
    arrow([(520, 102), (520, 210)], "cancel [participant, before start]", (528, 160), "start")
    P.append(text(495, 22, "updateMeetingLink [participant]", "middle", 11, MONO))
    P.append(f'<path d="M470,60 C470,30 520,30 520,60" fill="none" stroke="{INK}" stroke-width="1.3" marker-end="url(#solid)"/>')
    # final states
    for fx, fy in [(860, 270), ]:
        pass
    P.append(text(20, 285, "DECLINED, EXPIRED, CANCELLED and COMPLETED are terminal states: every action is rejected.", size=11, italic=True))
    return svg(W, H, P)


# =========================================================================== Figure: State pattern structure
def state_pattern():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b
    inv = box("Invitation", 20, 30, 300, stereo="context",
              attrs=["- status : InvitationStatus"],
              methods=["+ accept(actorId, now)", "+ decline(actorId, reason, now)", "+ cancel(actorId, reason, now)",
                       "+ updateMeetingLink(actorId, link, now)", "+ advanceClock(now) : boolean",
                       "+ allowedActions(viewerId) : Set", "~ transitionTo(next, note, now)", "- state() : InvitationState"])
    reg = box("InvitationStates", 20, 245, 300, methods=["+ of(status) : InvitationState {static}"], compact=False)
    reg.ah = 0; reg.h = reg.head + reg.mh
    st = box("InvitationState", 420, 30, 310, stereo="interface", italic=True,
             methods=["+ status() : InvitationStatus", "+ accept(inv, actor, now)", "+ decline(inv, actor, reason, now)",
                      "+ cancel(inv, actor, reason, now)", "+ updateMeetingLink(inv, actor, link, now)",
                      "+ onTimePassed(inv, now) : boolean", "+ allowedActions(inv, viewer) : Set",
                      "(defaults throw IllegalTransition)"])
    names = ["PendingState", "ConfirmedState", "DeclinedState", "CancelledState", "ExpiredState", "CompletedState"]
    sub = [box(n, 20 + i * 137, 340, 130) for i, n in enumerate(names)]
    check(B.values())
    P = [edge([inv.right(.25), (st.x, inv.right(.25)[1])], "dep", "delegates to", (370, inv.right(.25)[1] - 6), "middle"),
         edge([inv.bottom(.5), reg.top(.5)], "dep", "looks up", (178, (inv.y + inv.h + reg.y) / 2 + 4)),
         edge([reg.right(.5), (380, reg.right(.5)[1]), (380, st.y + st.h - 10), (st.x, st.y + st.h - 10)], "dep")]
    P.append(text(330, reg.right(.5)[1] - 6, "returns"))
    P.append(tree(st, sub, "real", bar=318))
    W = 850
    H = max(b.y + b.h for b in B.values()) + 20
    return svg(W, H, P + [b.svg() for b in B.values()])


# =========================================================================== Figure: Strategy structure
def strategy_pattern():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b
    ctx = box("MatchingService", 20, 30, 330, stereo="context",
              attrs=["- strategies : Map<String, RankingStrategy>"],
              methods=["+ recommend(userId, topic, key) : Result", "+ strategy(key) : RankingStrategy"])
    st = box("RankingStrategy", 420, 30, 310, stereo="interface", italic=True,
             methods=["+ key() : String", "+ label() : String", "+ comparator() : Comparator<Recommendation>"])
    e = box("EarliestAvailableStrategy", 360, 190, 230, methods=["+ comparator()"])
    m = box("MostCommonSlotsStrategy", 605, 190, 220, methods=["+ comparator()"])
    rec = box("Recommendation", 20, 175, 300, stereo="record",
              attrs=["partnerId : Long", "commonSlots : List<Instant>", "earliestSlot : Instant",
                     "commonSlotCount : int", "reason : String"])
    check(B.values())
    P = [edge([ctx.right(.4), (st.x, ctx.right(.4)[1])], "aggr", "1..*", (395, ctx.right(.4)[1] - 6), "middle"),
         tree(st, [e, m], "real"),
         edge([(rec.top(.5)[0], ctx.y + ctx.h), rec.top(.5)], "dep", "sorts", (rec.top(.5)[0] + 8, (ctx.y + ctx.h + rec.y) / 2 + 4))]
    W, H = 845, max(b.y + b.h for b in B.values()) + 20
    return svg(W, H, P + [b.svg() for b in B.values()])


# =========================================================================== Figure: Decorator structure
def decorator_pattern():
    component = Box("PartnerEligibility", 296, 20, 298, stereo="interface", italic=True,
                    methods=["+ evaluate(ctx : MatchContext) : boolean"])
    topics = Box("TopicEligibilityDecorator", 8, 166, 270, stereo="decorator",
                 attrs=["- wrapped : PartnerEligibility"],
                 methods=["+ evaluate(ctx) : boolean"])
    student = Box("StudentEligibility", 310, 166, 270, stereo="concrete component",
                  methods=["+ evaluate(ctx) : boolean"])
    availability = Box("AvailabilityEligibilityDecorator", 604, 166, 280, stereo="decorator",
                       attrs=["- wrapped : PartnerEligibility"],
                       methods=["+ evaluate(ctx) : boolean"])
    boxes = [component, topics, student, availability]
    check(boxes)
    y = component.left(.45)[1]
    left = topics.top(.14)
    right = availability.top(.86)
    parts = [
        tree(component, [topics, student, availability], "real", bar=128),
        edge([left, (left[0], y), component.left(.45)], "assoc", "wraps 1", (180, y - 7), "middle"),
        edge([right, (right[0], y), component.right(.45)], "assoc", "wraps 1", (710, y - 7), "middle"),
        text(445, 280, "AppConfig wraps StudentEligibility with the topic decorator, then the availability decorator.",
             "middle", size=12, italic=True),
    ]
    return svg(890, 315, parts + [box.svg() for box in boxes])


# =========================================================================== Figure: Builder + Factory Method
def creational():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b
    svc = box("InvitationService", 20, 40, 230, stereo="director / client", methods=["+ create(senderId, req)"])
    bld = box("Invitation.Builder", 300, 30, 250, stereo="builder",
              methods=["+ from(sender) : Builder", "+ to(receiver) : Builder", "+ topic(t) : Builder",
                       "+ startingAt(start) : Builder", "+ message(m) : Builder", "+ createdAt(now) : Builder",
                       "+ build() : Invitation"])
    prod = box("Invitation", 620, 70, 150, stereo="product", methods=["- Invitation()"])
    fac = box("AccountFactory", 20, 260, 330, stereo="abstract creator", italic=True,
              methods=["+ create(req : NewAccount) : User {final}", "# instantiate(...) : User {abstract}",
                       "# applyDefaults(user, req)"])
    sf = box("StudentAccountFactory", 20, 400, 195, methods=["# instantiate(...)"])
    af = box("AdminAccountFactory", 225, 400, 185, methods=["# instantiate(...)"])
    user = box("User", 470, 300, 140, stereo="product", attrs=["- role : Role"])
    seed = box("AuthService, DemoDataSeeder", 20, 500, 390, stereo="clients")
    check(B.values())
    P = [group("Builder", [svc, bld, prod]), group("Factory Method", [fac, sf, af, user, seed]),
         edge([svc.right(.5), (bld.x, svc.right(.5)[1])], "dep", "uses", (275, svc.right(.5)[1] - 6), "middle"),
         edge([bld.right(.35), (prod.x, bld.right(.35)[1])], "dep", "«creates»", (585, bld.right(.35)[1] - 6), "middle"),
         tree(fac, [sf, af]),
         edge([fac.right(.5), (user.x, fac.right(.5)[1])], "dep", "«creates»", (410, fac.right(.5)[1] - 6), "middle"),
         edge([(sf.bottom()[0], seed.y), sf.bottom()], "dep", "uses", (sf.bottom()[0] + 8, seed.y - 16)),
         edge([(af.bottom()[0], seed.y), af.bottom()], "dep", "uses", (af.bottom()[0] + 8, seed.y - 16))]
    W, H = 790, max(b.y + b.h for b in B.values()) + 24
    return svg(W, H, P + [b.svg() for b in B.values()])


# =========================================================================== Milestone 2 figures
def observer_pattern():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b
    svc = box("InvitationService", 20, 30, 230, stereo="client",
              methods=["+ create / accept / decline(...)", "+ cancel / leaveFeedback(...)"])
    pub = box("InvitationEventPublisher", 345, 30, 290, stereo="subject",
              attrs=["- observers : List<InvitationObserver>"],
              methods=["+ attach(o : InvitationObserver)", "+ detach(o : InvitationObserver)",
                       "+ publish(e : InvitationEvent)", "+ publishAll(inv : Invitation)"])
    obs = box("InvitationObserver", 735, 30, 210, stereo="interface", italic=True,
              methods=["+ onInvitationEvent(e)"])
    inv = box("Invitation", 20, 215, 285, stereo="event source",
              attrs=["- pendingEvents : List<PendingEvent>"],
              methods=["~ recordEvent(type, actor, note, now)", "+ drainEvents() : List<InvitationEvent>"])
    ev = box("InvitationEvent", 380, 215, 245, stereo="record",
             attrs=["type : InvitationEventType", "invitationId : Long", "senderId, receiverId : Long",
                    "actorId : Long (null = system)", "previousStatus", "topic, startTime", "note, occurredAt"])
    no = box("NotificationObserver", 655, 175, 185, stereo="concrete observer", methods=["+ onInvitationEvent(e)"])
    au = box("AuditLogObserver", 855, 175, 170, stereo="concrete observer", methods=["+ onInvitationEvent(e)"])
    n = box("Notification", 655, 300, 185, stereo="entity")
    a = box("AuditLogEntry", 855, 300, 170, stereo="entity")
    check(B.values())
    dx = 362
    P = [edge([svc.right(.5), (pub.x, svc.right(.5)[1])], "dep", "publishAll(inv)", (297, svc.right(.5)[1] - 6), "middle"),
         edge([svc.bottom(.5), (svc.bottom(.5)[0], inv.y)], "dep", "changes", (svc.bottom(.5)[0] + 8, (svc.y + svc.h + inv.y) / 2 + 4)),
         edge([(dx, pub.y + pub.h), (dx, inv.y + 30), (inv.x + inv.w, inv.y + 30)], "dep"),
         text(dx + 6, (pub.y + pub.h + inv.y) / 2 + 4, "drainEvents()"),
         edge([(ev.top(.6)[0], pub.y + pub.h), ev.top(.6)], "dep", "passes", (ev.top(.6)[0] + 8, (pub.y + pub.h + ev.y) / 2 + 4)),
         edge([pub.right(.3), (obs.x, pub.right(.3)[1])], "aggr", "observers *", (685, pub.right(.3)[1] - 6), "middle"),
         tree(obs, [no, au], "real", bar=150),
         edge([no.bottom(.5), n.top(.5)], "dep", "«creates»", (no.bottom(.5)[0] + 8, (no.y + no.h + n.y) / 2 + 4)),
         edge([au.bottom(.5), a.top(.5)], "dep", "«creates»", (au.bottom(.5)[0] + 8, (au.y + au.h + a.y) / 2 + 4)),
         text(20, 412, "Services call publishAll(inv) after every change; observers run in @Order, inside the same transaction.",
              size=12, italic=True)]
    return svg(1040, 430, P + [b.svg() for b in B.values()])


def decorator_pattern_m2():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b
    comp = box("PartnerEligibility", 20, 150, 290, stereo="interface", italic=True,
               methods=["+ evaluate(ctx : MatchContext) : boolean"])
    st = box("StudentEligibility", 380, 20, 300, stereo="concrete component", methods=["+ evaluate(ctx) : boolean"])
    bl = box("BlockedPartnerEligibilityDecorator", 380, 125, 300, stereo="decorator  (new in Milestone 2)",
             attrs=["- wrapped : PartnerEligibility"], methods=["+ evaluate(ctx) : boolean"])
    tp = box("TopicEligibilityDecorator", 380, 230, 300, stereo="decorator",
             attrs=["- wrapped : PartnerEligibility"], methods=["+ evaluate(ctx) : boolean"])
    av = box("AvailabilityEligibilityDecorator", 380, 335, 300, stereo="decorator",
             attrs=["- wrapped : PartnerEligibility"], methods=["+ evaluate(ctx) : boolean"])
    check(B.values())
    P = [side_bus(comp, [st, bl, tp, av], 345),
         group("decorators", [bl, tp, av], pad=10, top_pad=22),
         edge([(370, av.y + av.h - 12), (165, av.y + av.h - 12), comp.bottom(.5)], "assoc", "wraps 1", (172, av.y + av.h - 18))]
    # runtime nesting built by AppConfig
    x0, y0 = 715, 40
    P.append(text(x0 + 85, 26, "AppConfig.partnerEligibility()", "middle", size=11, bold=True))
    labels = ["Availability", "Topic", "Blocked  (new)", "Student"]
    for i, lab in enumerate(labels):
        x, y, w, h = x0 + i * 13, y0 + i * 36, 170 - i * 26, 300 - i * 72
        dash = ' stroke-dasharray="5,3"' if "new" in lab else ''
        P.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#fff" stroke="{INK}" stroke-width="1.1"{dash}/>')
        P.append(text(x + w / 2, y + 22, lab, "middle", size=11, bold=i == 3))
    P.append(text(x0 + 85, y0 + 326, "The first failing check stops", "middle", size=10.5, italic=True))
    P.append(text(x0 + 85, y0 + 340, "evaluation and records the reason.", "middle", size=10.5, italic=True))
    P.append(text(20, 470, "Evaluation order: student → blocked → topic → availability. Each decorator calls the wrapped component first.",
                  size=12, italic=True))
    return svg(900, 490, P + [b.svg() for b in B.values()])


def strategy_pattern_m2():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b
    ctx = box("MatchingService", 20, 30, 330, stereo="context",
              attrs=["- strategies : Map<String, RankingStrategy>"],
              methods=["+ recommend(userId, topic, key) : Result", "+ strategy(key) : RankingStrategy"])
    st = box("RankingStrategy", 460, 30, 310, stereo="interface", italic=True,
             methods=["+ key() : String", "+ label() : String", "+ comparator() : Comparator<Recommendation>"])
    rec = box("Recommendation", 20, 175, 300, stereo="record",
              attrs=["partnerId : Long", "earliestSlot : Instant", "commonSlotCount : int",
                     "timezoneGapMinutes : int   (new)", "reason, bio, experienceLevel"])
    e = box("EarliestAvailableStrategy", 140, 335, 225, methods=["key = \"earliest\""])
    m = box("MostCommonSlotsStrategy", 380, 335, 215, methods=["key = \"most-slots\""])
    t = box("SimilarTimezoneStrategy", 610, 335, 225, stereo="new in Milestone 2", methods=["key = \"timezone\""])
    check(B.values())
    P = [edge([ctx.right(.4), (st.x, ctx.right(.4)[1])], "aggr", "1..*", (405, ctx.right(.4)[1] - 6), "middle"),
         edge([(rec.top(.5)[0], ctx.y + ctx.h), rec.top(.5)], "dep", "sorts", (rec.top(.5)[0] + 8, (ctx.y + ctx.h + rec.y) / 2 + 4)),
         tree(st, [e, m, t], "real", bar=312)]
    W, H = 860, max(b.y + b.h for b in B.values()) + 20
    return svg(W, H, P + [b.svg() for b in B.values()])


def state_pattern_m2():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b
    inv = box("Invitation", 20, 30, 300, stereo="context",
              attrs=["- status : InvitationStatus"],
              methods=["+ accept / decline / cancel(...)", "+ updateMeetingLink(...)",
                       "+ leaveFeedback(actorId, text, now)", "+ advanceClock(now) : boolean",
                       "+ allowedActions(viewerId) : Set", "~ transitionTo(next, actor, note, now)",
                       "- state() : InvitationState"])
    st = box("InvitationState", 420, 30, 330, stereo="interface", italic=True,
             methods=["+ accept / decline / cancel(inv, ...)", "+ updateMeetingLink(inv, actor, link, now)",
                      "+ leaveFeedback(inv, actor, text, now)", "+ onTimePassed(inv, now) : boolean",
                      "+ allowedActions(inv, viewer) : Set", "(defaults throw IllegalTransition)"])
    names = ["PendingState", "ConfirmedState", "DeclinedState", "CancelledState", "ExpiredState"]
    sub = [box(nm, 20 + i * 137, 240, 132) for i, nm in enumerate(names)]
    done = box("CompletedState", 705, 240, 175, methods=["+ leaveFeedback(...)", "+ allowedActions(...)"])
    check(B.values())
    P = [edge([inv.right(.25), (st.x, inv.right(.25)[1])], "dep", "delegates to", (370, inv.right(.25)[1] - 6), "middle"),
         tree(st, sub + [done], "real", bar=215),
         text(880, 350, "CompletedState overrides leaveFeedback: participants only, once each", "end", size=11, italic=True),
         text(880, 364, "(403 for anyone else, 409 for a second note).", "end", size=11, italic=True)]
    W = 900
    return svg(W, 380, P + [b.svg() for b in B.values()])


def statechart_m2():
    W, H = 920, 300
    P = []
    nodes = {"PENDING": (110, 60, 150), "CONFIRMED": (420, 60, 150), "COMPLETED": (720, 60, 150),
             "DECLINED": (40, 210, 150), "CANCELLED": (420, 210, 150), "EXPIRED": (230, 210, 150)}
    h = 42
    for name, (x, y, w) in nodes.items():
        P.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="20" fill="#fff" stroke="{INK}" stroke-width="1.4"/>')
        P.append(text(x + w / 2, y + 26, name, "middle", 13, bold=True))

    def arrow(pts, label=None, at=None, anchor="middle"):
        d = "M" + " L".join(f"{a},{b}" for a, b in pts)
        P.append(f'<path d="{d}" fill="none" stroke="{INK}" stroke-width="1.3" marker-end="url(#solid)"/>')
        if label:
            P.append(text(at[0], at[1], label, anchor, 11, MONO))

    P.append(f'<circle cx="40" cy="81" r="9" fill="{INK}"/>')
    arrow([(49, 81), (110, 81)], "create", (80, 72))
    arrow([(260, 81), (420, 81)], "accept [receiver]", (340, 72))
    arrow([(570, 81), (720, 81)], "[end time passed]", (645, 72))
    arrow([(150, 102), (150, 150), (115, 150), (115, 210)], "decline [receiver]", (122, 190), "start")
    arrow([(205, 102), (205, 160), (305, 160), (305, 210)], "[start time passed]", (312, 190), "start")
    arrow([(240, 102), (240, 130), (470, 130), (470, 210)], "withdraw [sender] / slot taken / block", (250, 125), "start")
    arrow([(520, 102), (520, 210)], "cancel [participant, before start]", (528, 160), "start")
    P.append(text(495, 22, "updateMeetingLink [participant]", "middle", 11, MONO))
    P.append(f'<path d="M470,60 C470,30 520,30 520,60" fill="none" stroke="{INK}" stroke-width="1.3" marker-end="url(#solid)"/>')
    P.append(text(800, 22, "leaveFeedback [participant, once]", "middle", 11, MONO))
    P.append(f'<path d="M770,60 C770,30 820,30 820,60" fill="none" stroke="{INK}" stroke-width="1.3" marker-end="url(#solid)"/>')
    P.append(text(20, 285, "DECLINED, EXPIRED and CANCELLED are terminal. COMPLETED allows only leaveFeedback, once per participant.",
                  size=11, italic=True))
    return svg(W, H, P)


def domain_m2():
    B = {}
    def box(*a, **k):
        b = Box(*a, **k); B[b.name] = b; return b
    inv = box("Invitation", 20, 20, 285, stereo="entity",
              attrs=["- id : Long", "- sender, receiver : User", "- status : InvitationStatus",
                     "- … Milestone 1 fields", "- feedback : List<SessionFeedback>"],
              methods=["+ leaveFeedback(actor, text, now)", "+ drainEvents() : List<InvitationEvent>"])
    fb = box("SessionFeedback", 20, 240, 285, stereo="entity",
             attrs=["- id : Long", "- invitation : Invitation", "- author : User", "- recipient : User",
                    "- text : String  (≤ 1000)", "- createdAt : Instant"])
    user = box("User", 370, 20, 255, stereo="entity",
               attrs=["- id : Long", "- displayName : String", "- … Milestone 1 fields", "- bio : String",
                      "- experienceLevel : ExperienceLevel", "- targetRoles : String"],
               methods=["+ updateAbout(bio, level, roles)"])
    lvl = box("ExperienceLevel", 390, 220, 160, stereo="enum", attrs=["BEGINNER", "INTERMEDIATE", "ADVANCED"], compact=False)
    evt = box("InvitationEventType", 390, 330, 240, stereo="enum",
              attrs=["CREATED, ACCEPTED, DECLINED,", "CANCELLED, EXPIRED, COMPLETED,", "MEETING_LINK_CHANGED,",
                     "FEEDBACK_LEFT"], compact=False)
    for b in (lvl, evt):
        b.mh = 0; b.h = b.head + b.ah
    nt = box("Notification", 680, 20, 215, stereo="entity",
             attrs=["- id : Long", "- recipient : User", "- type : InvitationEventType", "- invitationId : Long",
                    "- text : String", "- readAt : Instant", "- createdAt : Instant"])
    ub = box("UserBlock", 680, 215, 215, stereo="entity",
             attrs=["- id : Long", "- blocker : User", "- blocked : User", "- createdAt : Instant"])
    al = box("AuditLogEntry", 680, 355, 215, stereo="entity",
             attrs=["- id : Long", "- type : InvitationEventType", "- invitationId : Long", "- actorId : Long",
                    "- summary : String", "- occurredAt : Instant"])
    check(B.values())
    P = []
    y1, y2 = inv.y + 52, inv.y + 82
    for y, lab in ((y1, "sender"), (y2, "receiver")):
        P.append(edge([(inv.x + inv.w, y), (user.x, y)], "assoc"))
        P.append(text((inv.x + inv.w + user.x) / 2, y - 5, lab, "middle", size=10.5))
        P.append(text(inv.x + inv.w + 4, y + 13, "*", size=10.5))
        P.append(text(user.x - 4, y + 13, "1", "end", size=10.5))
    P.append(edge([(160, inv.y + inv.h + 15), (160, fb.y)], "comp"))
    P.append(text(166, inv.y + inv.h + 16, "1", size=10.5))
    P.append(text(166, fb.y - 6, "0..2", size=10.5))
    fy = fb.y + 30
    P.append(edge([(fb.x + fb.w, fy), (340, fy), (340, user.y + user.h - 20), (user.x, user.y + user.h - 20)], "assoc"))
    P.append(text(310, fy + 15, "author,", size=10.5))
    P.append(text(310, fy + 29, "recipient", size=10.5))
    P.append(edge([(nt.x, nt.y + 50), (user.x + user.w, nt.y + 50)], "assoc"))
    P.append(text((nt.x + user.x + user.w) / 2, nt.y + 64, "recipient", "middle", size=10.5))
    by = ub.y + 50
    P.append(edge([(ub.x, by), (652, by), (652, user.y + user.h - 40), (user.x + user.w, user.y + user.h - 40)], "assoc"))
    P.append(text(646, by - 6, "blocker, blocked", "end", size=10.5))
    P.append(text(20, 520, "Only classes and fields added in Milestone 2 are shown; Figure 1 shows the rest of the model.",
                  size=12, italic=True))
    return svg(910, 540, P + [b.svg() for b in B.values()])


def er_m2():
    users = Table("users", 300, 20, 270, [("PK", "id", "BIGINT"), ("", "… Milestone 1 columns", ""),
                                          ("", "bio", "VARCHAR(500)"), ("", "experience_level", "VARCHAR(20)"),
                                          ("", "target_roles", "VARCHAR(120)")])
    inv = Table("invitations", 20, 20, 240, [("PK", "id", "BIGINT"), ("", "… Milestone 1 columns", "")])
    fb = Table("session_feedback", 20, 140, 240, [("PK", "id", "BIGINT"), ("FK", "invitation_id", "BIGINT"),
                                                  ("FK", "author_id", "BIGINT"), ("FK", "recipient_id", "BIGINT"),
                                                  ("", "text", "VARCHAR(1000)"), ("", "created_at", "DATETIME")])
    nt = Table("notifications", 620, 20, 260, [("PK", "id", "BIGINT"), ("FK", "recipient_id", "BIGINT"),
                                               ("", "type", "VARCHAR(30)"), ("", "invitation_id", "BIGINT"),
                                               ("", "topic", "VARCHAR(20)"), ("", "session_start", "DATETIME"),
                                               ("", "text", "VARCHAR(300)"), ("", "read_at", "DATETIME"),
                                               ("", "created_at", "DATETIME")])
    ub = Table("user_blocks", 620, 225, 260, [("PK", "id", "BIGINT"), ("FK", "blocker_id", "BIGINT"),
                                              ("FK", "blocked_id", "BIGINT"), ("", "created_at", "DATETIME")])
    al = Table("audit_log", 300, 190, 270, [("PK", "id", "BIGINT"), ("", "type", "VARCHAR(30)"),
                                            ("", "invitation_id", "BIGINT"), ("", "actor_id", "BIGINT"),
                                            ("", "summary", "VARCHAR(300)"), ("", "occurred_at", "DATETIME")])
    P = []
    P.append(crow([(140, inv.y + inv.h), (140, fb.y)], one_at=(146, inv.y + inv.h + 14), many_at=(146, fb.y - 5)))
    ay = fb.row(2)
    P.append(crow([(fb.x + fb.w, ay), (280, ay), (280, users.row(3)), (users.x, users.row(3))],
                  one_at=(286, users.row(3) - 4), many_at=(264, ay - 4)))
    P.append(crow([(nt.x, nt.row(1)), (users.x + users.w, nt.row(1))], one_at=(576, nt.row(1) - 4), many_at=(606, nt.row(1) - 4)))
    P.append(crow([(ub.x, ub.row(1)), (595, ub.row(1)), (595, users.row(4)), (users.x + users.w, users.row(4))],
                  one_at=(576, users.row(4) - 4), many_at=(602, ub.row(1) - 4)))
    notes = [text(20, 344, "session_feedback.author_id and recipient_id and user_blocks.blocker_id and blocked_id all reference users.", size=11, italic=True),
             text(20, 360, "Unique (invitation_id, author_id) in session_feedback and (blocker_id, blocked_id) in user_blocks.", size=11, italic=True),
             text(20, 376, "audit_log keeps plain ids (no foreign keys). New users columns are nullable, so Milestone 1 data upgrades in place.", size=11, italic=True)]
    return svg(900, 392, P + notes + [t.svg() for t in (users, inv, fb, nt, ub, al)])


FIGURES = {"domain_class": domain, "er_diagram": er, "state_machine": statechart, "pattern_state": state_pattern,
           "pattern_strategy": strategy_pattern, "pattern_decorator": decorator_pattern, "pattern_creational": creational,
           # Milestone 2
           "pattern_observer": observer_pattern, "pattern_decorator_m2": decorator_pattern_m2,
           "pattern_strategy_m2": strategy_pattern_m2, "pattern_state_m2": state_pattern_m2,
           "state_machine_m2": statechart_m2, "domain_class_m2": domain_m2, "er_diagram_m2": er_m2}

if __name__ == "__main__":
    for name, fn in FIGURES.items():
        (OUT / f"{name}.svg").write_text(fn())
    print("wrote", ", ".join(f"{n}.svg" for n in FIGURES))
