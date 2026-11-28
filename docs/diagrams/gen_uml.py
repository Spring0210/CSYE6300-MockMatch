"""Generates the UML class diagram and session state diagram as SVG.

    python3 docs/diagrams/gen_uml.py      -> docs/diagrams/class_diagram.svg, state_diagram.svg
"""
from pathlib import Path
from html import escape

OUT = Path(__file__).parent
CH = 6.25          # approx. width of one 10.5px monospace character
LINE = 14
MONO = "Menlo, Consolas, 'DejaVu Sans Mono', monospace"
SANS = "'Helvetica Neue', Arial, sans-serif"

PATTERN_COLORS = {
    "Factory Method": ("#EAF2FB", "#4A78B5"),
    "Builder":        ("#EEF7EC", "#4E8F45"),
    "Mediator":       ("#FBF1E6", "#B5732E"),
    "Strategy":       ("#F3EEFA", "#7A57B0"),
    "State":          ("#FBEDEF", "#B04A5A"),
}


class Box:
    def __init__(self, name, x, y, w, stereo=None, attrs=(), methods=(), italic=False):
        self.name, self.x, self.y, self.w = name, x, y, w
        self.stereo, self.attrs, self.methods, self.italic = stereo, list(attrs), list(methods), italic
        self.head = 20 + (12 if stereo else 0)
        self.ah = LINE * len(self.attrs) + 6 if self.attrs else 6
        self.mh = LINE * len(self.methods) + 6 if self.methods else 6
        self.compact = not self.attrs and not self.methods
        self.h = self.head if self.compact else self.head + self.ah + self.mh
        widest = max([len(s) for s in self.attrs + self.methods] + [0]) * CH + 14
        if widest > w: print(f"WARN {name} too narrow: needs {widest:.0f}, has {w}")

    # anchor helpers (f = fraction along the side)
    def top(self, f=.5):    return (self.x + self.w * f, self.y)
    def bottom(self, f=.5): return (self.x + self.w * f, self.y + self.h)
    def left(self, f=.5):   return (self.x, self.y + self.h * f)
    def right(self, f=.5):  return (self.x + self.w, self.y + self.h * f)

    def svg(self):
        x, y, w = self.x, self.y, self.w
        o = [f'<rect x="{x}" y="{y}" width="{w}" height="{self.h}" rx="3" fill="#fff" stroke="#333" stroke-width="1.1"/>']
        ty = y + 14
        if self.stereo:
            o.append(f'<text x="{x + w / 2}" y="{ty - 1}" text-anchor="middle" font-family="{SANS}" font-size="10" fill="#555">«{self.stereo}»</text>')
            ty += 12
        style = ' font-style="italic"' if self.italic else ''
        o.append(f'<text x="{x + w / 2}" y="{ty + 1}" text-anchor="middle" font-family="{SANS}" font-size="12.5" font-weight="700"{style}>{escape(self.name)}</text>')
        if self.compact:
            return "\n".join(o)
        yy = y + self.head
        o.append(f'<line x1="{x}" y1="{yy}" x2="{x + w}" y2="{yy}" stroke="#333" stroke-width=".8"/>')
        for i, a in enumerate(self.attrs):
            o.append(f'<text x="{x + 7}" y="{yy + 13 + i * LINE}" font-family="{MONO}" font-size="10.5">{escape(a)}</text>')
        yy += self.ah
        o.append(f'<line x1="{x}" y1="{yy}" x2="{x + w}" y2="{yy}" stroke="#333" stroke-width=".8"/>')
        for i, m in enumerate(self.methods):
            italic = ' font-style="italic"' if m.endswith("{abstract}") else ''
            o.append(f'<text x="{x + 7}" y="{yy + 13 + i * LINE}" font-family="{MONO}" font-size="10.5"{italic}>{escape(m)}</text>')
        return "\n".join(o)


def overlaps(a, b, pad=4):
    return not (a.x + a.w + pad <= b.x or b.x + b.w + pad <= a.x or a.y + a.h + pad <= b.y or b.y + b.h + pad <= a.y)


def marker_defs():
    return """<defs>
<marker id="tri" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="13" markerHeight="13" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
  <path d="M1,1 L11,6 L1,11 z" fill="#fff" stroke="#333" stroke-width="1.1"/></marker>
<marker id="open" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="11" markerHeight="11" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
  <path d="M1,1 L11,6 L1,11" fill="none" stroke="#333" stroke-width="1.2"/></marker>
<marker id="diamond" viewBox="0 0 16 10" refX="1" refY="5" markerWidth="16" markerHeight="10" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
  <path d="M1,5 L8,1 L15,5 L8,9 z" fill="#fff" stroke="#333" stroke-width="1.1"/></marker>
<marker id="fdiamond" viewBox="0 0 16 10" refX="1" refY="5" markerWidth="16" markerHeight="10" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
  <path d="M1,5 L8,1 L15,5 L8,9 z" fill="#333" stroke="#333" stroke-width="1.1"/></marker>
<marker id="nest" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto" markerUnits="userSpaceOnUse">
  <circle cx="6" cy="6" r="5" fill="#fff" stroke="#333" stroke-width="1.1"/><path d="M6,2 V10 M2,6 H10" stroke="#333" stroke-width="1.1"/></marker>
<marker id="sarrow" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="10" markerHeight="10" orient="auto" markerUnits="userSpaceOnUse">
  <path d="M1,1 L11,6 L1,11 z" fill="#333"/></marker>
</defs>"""


def edge(points, kind, label=None, label_at=None, anchor="start"):
    """kind: gen | real | assoc | aggr | comp | dep | nest"""
    d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in points)
    dash = ' stroke-dasharray="5,4"' if kind in ("real", "dep") else ""
    end = {"gen": "tri", "real": "tri", "assoc": "open", "aggr": "open", "comp": "open", "dep": "open", "nest": "nest"}[kind]
    start = {"aggr": ' marker-start="url(#diamond)"', "comp": ' marker-start="url(#fdiamond)"'}.get(kind, "")
    o = [f'<path d="{d}" fill="none" stroke="#333" stroke-width="1.1"{dash}{start} marker-end="url(#{end})"/>']
    if label:
        lx, ly = label_at
        o.append(f'<text x="{lx}" y="{ly}" text-anchor="{anchor}" font-family="{SANS}" font-size="10.5" fill="#222">{escape(label)}</text>')
    return "\n".join(o)


def tree(parent, children, kind="gen", gap=None):
    """Generalisation 'bus': one triangle on the parent, branches to each child's top."""
    px, py = parent.bottom()
    top = min(c.y for c in children)
    bar = py + (top - py) / 2 if gap is None else py + gap
    dash = ' stroke-dasharray="5,4"' if kind == "real" else ""
    o = [edge([(px, bar), (px, py)], kind)]
    xs = [c.top()[0] for c in children] + [px]
    o.append(f'<path d="M{min(xs)},{bar} H{max(xs)}" stroke="#333" stroke-width="1.1" fill="none"{dash}/>')
    for c in children:
        cx, cy = c.top()
        o.append(f'<path d="M{cx},{bar} V{cy}" stroke="#333" stroke-width="1.1" fill="none"{dash}/>')
    return "\n".join(o)


def cluster(name, boxes, pad=10, top_pad=22):
    fill, stroke = PATTERN_COLORS[name]
    x0 = min(b.x for b in boxes) - pad
    y0 = min(b.y for b in boxes) - top_pad
    x1 = max(b.x + b.w for b in boxes) + pad
    y1 = max(b.y + b.h for b in boxes) + pad
    return (f'<rect x="{x0}" y="{y0}" width="{x1 - x0}" height="{y1 - y0}" rx="8" fill="{fill}" stroke="{stroke}" stroke-width="1.2" stroke-dasharray="6,3"/>'
            f'<text x="{x0 + 8}" y="{y0 + 15}" font-family="{SANS}" font-size="12" font-weight="700" fill="{stroke}">{escape(name)} pattern</text>')


# ------------------------------------------------------------------ class diagram
def class_diagram():
    B = {}

    def box(*a, **k):
        b = Box(*a, **k)
        B[b.name] = b
        return b

    # Column A: users & factories
    box("RegistrationForm", 20, 30, 260, stereo="record",
        attrs=["name, email : String", "level : Level", "skills : Set<String>",
               "targetRole, company : String", "yearsExperience : int"])
    box("UserFactory", 20, 185, 260, stereo="abstract", italic=True,
        attrs=["# ids : IdGenerator"],
        methods=["+ forType(type) : UserFactory", "+ register(form) : User {final}",
                 "# createUser(id, form) {abstract}", "# validateSpecific(form) {abstract}"])
    box("CandidateFactory", 20, 340, 125, methods=["# createUser()"])
    box("InterviewerFactory", 155, 340, 125, methods=["# createUser()"])
    box("User", 20, 435, 260, stereo="abstract", italic=True,
        attrs=["- id : String", "- name : String", "- email : String", "- level : Level",
               "- skills : Set<String>"],
        methods=["+ getType() : UserType {abstract}"])
    box("Interviewer", 20, 615, 225,
        attrs=["- company : String", "- yearsExperience : int", "- supportedTypes : Set<Type>",
               "- openSlots : Set<TimeSlot>", "- bookedSlots : Set<TimeSlot>"],
        methods=["+ supports(type) : boolean", "+ isAvailable(slot) : boolean",
                 "+ reserve(slot)", "+ release(slot)"])
    box("Candidate", 255, 615, 148, attrs=["- targetRole : String"])
    box("TimeSlot", 20, 860, 225, stereo="value object",
        attrs=["- start : LocalDateTime", "- minutes : int"],
        methods=["+ parse(text) : TimeSlot"])

    # Column B: mediator, repository, request/builder
    box("MatchmakingMediator", 410, 50, 300, stereo="interface", italic=True,
        methods=["+ register(type, form) : User", "+ addAvailability(id, slot)",
                 "+ newRequest(candidateId) : Builder", "+ submitRequest(builder) : Request",
                 "+ setMatchingStrategy(strategy)", "+ findMatches(reqId, n) : List<Proposal>",
                 "+ book(reqId, proposal) : Session", "+ autoMatch(reqId) : Optional<Session>",
                 "+ confirm / decline / start(sessionId)", "+ complete / cancel(sessionId)"])
    box("InterviewMatchmaker", 410, 310, 300,
        attrs=["- repo : PlatformRepository", "- ids : IdGenerator", "- strategy : MatchingStrategy"],
        methods=["- isEligible(request, interviewer)", "+ onSessionStateChanged(s, from, to)"])
    box("PlatformRepository", 410, 470, 300,
        attrs=["- users : Map<String, User>", "- requests : Map<String, Request>",
               "- sessions : Map<String, Session>"],
        methods=["+ save(..) / user(id) / session(id)"])
    box("InterviewRequest", 410, 640, 300,
        attrs=["- id : String", "- candidate : Candidate", "- type : InterviewType",
               "- targetLevel : Level", "- requiredSkills : Set<String>",
               "- preferredSlots : SortedSet<TimeSlot>", "- status : RequestStatus"],
        methods=["+ builder() : Builder", "+ excludeInterviewer(id)"])
    box("InterviewRequest.Builder", 410, 880, 300, stereo="nested static",
        methods=["+ candidate(c) / type(t) : Builder", "+ targetLevel(l) / skill(s) : Builder",
                 "+ preferredSlot(slot) / notes(n) : Builder", "+ validate() : Builder",
                 "+ build() : InterviewRequest"])

    # Column C: strategy, session, state
    box("MatchingStrategy", 760, 50, 300, stereo="interface", italic=True,
        methods=["+ name() : String", "+ score(request, interviewer, slot) : double"])
    box("BalancedStrategy", 760, 175, 150, methods=["+ score(..)"])
    box("SkillFirstStrategy", 920, 175, 150, methods=["+ score(..)"])
    box("EarliestSlotStrategy", 1080, 175, 160, methods=["+ score(..)"])
    box("InterviewSession", 760, 310, 300,
        attrs=["- id : String", "- request : InterviewRequest", "- interviewer : Interviewer",
               "- slot : TimeSlot", "- matchScore : double", "- state : SessionState",
               "- history : List<Transition>"],
        methods=["+ confirm() / decline(reason)", "+ start() / complete()", "+ cancel(reason)",
                 "~ transitionTo(next, note)"])
    box("SessionEventListener", 1085, 310, 180, stereo="interface", italic=True,
        methods=["+ onSessionStateChanged()"])
    box("SessionState", 760, 640, 270, stereo="interface", italic=True,
        methods=["+ status() : SessionStatus", "+ confirm(s) / decline(s, reason)",
                 "+ start(s) / complete(s)", "+ cancel(s, reason)",
                 "  (defaults throw InvalidTransition)"])
    states = ["PendingConfirmationState", "ScheduledState", "InProgressState", "CompletedState", "CancelledState"]
    for i, s in enumerate(states):
        box(s, 1080, 600 + i * 42, 180)

    names = list(B)
    for i, a in enumerate(names):
        for b in names[i + 1:]:
            assert not overlaps(B[a], B[b]), f"overlap: {a} / {b}"

    W = 1280
    H = max(b.y + b.h for b in B.values()) + 20
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">', marker_defs(),
         f'<rect width="{W}" height="{H}" fill="#fff"/>']
    o.append(cluster("Factory Method", [B["UserFactory"], B["CandidateFactory"], B["InterviewerFactory"]]))
    o.append(cluster("Mediator", [B["MatchmakingMediator"], B["InterviewMatchmaker"]]))
    o.append(cluster("Builder", [B["InterviewRequest"], B["InterviewRequest.Builder"]]))
    o.append(cluster("Strategy", [B["MatchingStrategy"], B["BalancedStrategy"], B["SkillFirstStrategy"], B["EarliestSlotStrategy"]]))
    o.append(cluster("State", [B["InterviewSession"], B["SessionState"]] + [B[s] for s in states]))

    E = []
    # Factory Method
    E.append(tree(B["UserFactory"], [B["CandidateFactory"], B["InterviewerFactory"]]))
    E.append(edge([B["UserFactory"].top(.75), B["RegistrationForm"].bottom(.75)], "dep", "«uses»", (222, 160)))
    E.append(edge([B["CandidateFactory"].bottom(.5), (82.5, B["User"].y)], "dep", "«creates»", (88, 412)))
    E.append(edge([B["InterviewerFactory"].bottom(.5), (217.5, B["User"].y)], "dep", "«creates»", (223, 412)))
    # User hierarchy
    E.append(tree(B["User"], [B["Interviewer"], B["Candidate"]]))
    E.append(edge([B["Interviewer"].bottom(.5), B["TimeSlot"].top(.5)], "comp", "openSlots, bookedSlots  0..*", (139, 848)))
    # Mediator
    mx = B["InterviewMatchmaker"]
    E.append(edge([mx.top(.5), B["MatchmakingMediator"].bottom(.5)], "real"))
    E.append(edge([mx.left(.35), (330, mx.left(.35)[1]), (330, 260), B["UserFactory"].right(.6)[0:1] + (260,)], "dep"))
    E.append(f'<text x="290" y="255" font-family="{SANS}" font-size="10.5">«uses»</text>')
    E.append(edge([mx.bottom(.5), B["PlatformRepository"].top(.5)], "comp", "repo  1", (566, 458)))
    E.append(edge([(mx.x + mx.w, mx.y + 20), (735, mx.y + 20), (735, 140), (B["MatchingStrategy"].x, 140)], "aggr"))
    E.append(f'<text x="731" y="240" text-anchor="end" font-family="{SANS}" font-size="10.5">strategy 1</text>')
    lis = B["SessionEventListener"]
    E.append(edge([(mx.x + mx.w * .8, mx.y), (mx.x + mx.w * .8, 256), (lis.x + lis.w / 2, 256), lis.top(.5)], "real"))
    E.append(f'<text x="1180" y="271" font-family="{SANS}" font-size="10.5">«realizes»</text>')
    # Repository associations
    repo = B["PlatformRepository"]
    E.append(edge([repo.left(.45), (B["User"].x + B["User"].w, repo.left(.45)[1])], "assoc", "users  *", (300, 503)))
    E.append(edge([repo.bottom(.5), B["InterviewRequest"].top(.5)], "assoc", "requests  *", (566, 628)))
    E.append(edge([repo.right(.5), (735, repo.right(.5)[1]), (735, 470), (B["InterviewSession"].x, 470)], "assoc"))
    E.append(f'<text x="716" y="532" font-family="{SANS}" font-size="10.5">sessions *</text>')
    # Request
    rq = B["InterviewRequest"]
    E.append(edge([rq.left(.12), (B["Candidate"].x + B["Candidate"].w / 2, rq.left(.12)[1]), B["Candidate"].bottom(.5)], "assoc", "candidate  1", (326, 677)))
    E.append(edge([rq.left(.8), (300, rq.left(.8)[1]), (300, B["TimeSlot"].y + 30), B["TimeSlot"].right(.4)[0:1] + (B["TimeSlot"].y + 30,)], "assoc"))
    E.append(f'<text x="306" y="{B["TimeSlot"].y + 24}" font-family="{SANS}" font-size="10.5">preferredSlots 1..*</text>')
    E.append(edge([B["InterviewRequest.Builder"].top(.5), rq.bottom(.5)], "nest", "builds", (566, 868)))
    # Strategy
    E.append(tree(B["MatchingStrategy"], [B["BalancedStrategy"], B["SkillFirstStrategy"], B["EarliestSlotStrategy"]], kind="real"))
    # Session / State
    ss = B["InterviewSession"]
    E.append(edge([ss.right(.3), (lis.x, ss.right(.3)[1])], "assoc"))
    E.append(edge([ss.bottom(.5), B["SessionState"].top(.5)], "aggr", "state  1  (current)", (918, 620)))
    st = B["SessionState"]
    bus_x = 1055
    sy = st.right(.5)[1]
    E.append(edge([(bus_x, sy), st.right(.5)], "real"))
    first, last = B[states[0]], B[states[-1]]
    E.append(f'<path d="M{bus_x},{first.left()[1]} V{last.left()[1]}" stroke="#333" stroke-dasharray="5,4" fill="none"/>')
    for s in states:
        y = B[s].left()[1]
        E.append(f'<path d="M{bus_x},{y} H{B[s].x}" stroke="#333" stroke-dasharray="5,4" fill="none"/>')

    o += E
    o += [b.svg() for b in B.values()]
    o.append("</svg>")
    return "\n".join(o)


# ------------------------------------------------------------------ state diagram
def state_diagram():
    W, H = 1000, 250
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">', marker_defs(),
         f'<rect width="{W}" height="{H}" fill="#fff"/>']
    fill, stroke = PATTERN_COLORS["State"]
    y, h = 50, 44
    nodes = {"PENDING_CONFIRMATION": (90, 190), "SCHEDULED": (360, 130), "IN_PROGRESS": (570, 130),
             "COMPLETED": (780, 130), "CANCELLED": (360, 130)}
    pos = {}
    for name, (x, w) in nodes.items():
        yy = 175 if name == "CANCELLED" else y
        pos[name] = (x, yy, w)
        o.append(f'<rect x="{x}" y="{yy}" width="{w}" height="{h}" rx="20" fill="{fill}" stroke="{stroke}" stroke-width="1.4"/>')
        o.append(f'<text x="{x + w / 2}" y="{yy + 27}" text-anchor="middle" font-family="{SANS}" font-size="12.5" font-weight="700">{name}</text>')

    def arrow(p, q, label=None, lx=0, ly=0, anchor="middle"):
        d = "M" + " L".join(f"{a},{b}" for a, b in [p] + q)
        o.append(f'<path d="{d}" fill="none" stroke="#333" stroke-width="1.3" marker-end="url(#sarrow)"/>')
        if label:
            o.append(f'<text x="{lx}" y="{ly}" text-anchor="{anchor}" font-family="{MONO}" font-size="11">{escape(label)}</text>')

    # initial and final pseudo-states
    o.append(f'<circle cx="35" cy="{y + h / 2}" r="8" fill="#333"/>')
    arrow((43, y + h / 2), [(90, y + h / 2)], "book()", 66, y + h / 2 - 8)
    for fx, fy in [(960, y + h / 2), (560, 175 + h / 2)]:
        o.append(f'<circle cx="{fx}" cy="{fy}" r="10" fill="#fff" stroke="#333" stroke-width="1.4"/><circle cx="{fx}" cy="{fy}" r="6" fill="#333"/>')
    arrow((280, y + h / 2), [(360, y + h / 2)], "confirm()", 320, y + h / 2 - 8)
    arrow((490, y + h / 2), [(570, y + h / 2)], "start()", 530, y + h / 2 - 8)
    arrow((700, y + h / 2), [(780, y + h / 2)], "complete()", 740, y + h / 2 - 8)
    arrow((910, y + h / 2), [(950, y + h / 2)])
    arrow((185, y + h), [(185, 197), (360, 197)], "decline() / cancel()", 192, 150, "start")
    arrow((425, y + h), [(425, 175)], "cancel()", 432, 140, "start")
    arrow((490, 175 + h / 2), [(550, 175 + h / 2)])
    o.append(f'<text x="575" y="205" font-family="{SANS}" font-size="11" fill="#555">mediator releases the slot and reopens the request</text>')
    o.append(f'<text x="790" y="118" font-family="{SANS}" font-size="11" fill="#555">request -&gt; FULFILLED</text>')
    o.append(f'<text x="600" y="118" font-family="{SANS}" font-size="11" fill="#555">cancel() not allowed</text>')
    o.append("</svg>")
    return "\n".join(o)


if __name__ == "__main__":
    (OUT / "class_diagram.svg").write_text(class_diagram())
    (OUT / "state_diagram.svg").write_text(state_diagram())
    print("wrote", OUT / "class_diagram.svg", OUT / "state_diagram.svg")
