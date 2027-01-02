"""Build question-specific reasoning solutions; validated against archived answer keys."""
from build_worked_math import *
import itertools, collections, ast, operator
order=['zero','one','two','three','four','five','six','seven','eight','nine','ten']
ordinal={'first':1,'second':2,'third':3,'fourth':4,'fifth':5,'sixth':6,'seventh':7,'eighth':8}
def num(s):
    s=s.lower().strip()
    return int(s) if s.isdigit() else order.index(s) if s in order else ordinal.get(s)
def norm(s):return re.sub(r'[^a-z0-9.-]','',s.lower())
def answer(i):return qs[i]['options'][qs[i]['answer']]
def check(i,val):
    a=answer(i).strip().lower().rstrip('.')
    if isinstance(val,int):return a==str(val) or (0<=val<len(order) and a==order[val]) or (val==0 and a=='none')
    return norm(str(val))==norm(a)
def verified(i,meaning,rule,steps,value):
    if check(i,value):
        add(i,meaning,rule,*steps);return True
    return False
def digits(i,t):
    m=re.search(r'(?:number|number formed)\s+(\d{5,})',t,re.I)
    if not m:return False
    original=list(map(int,m[1])); vals=original.copy(); edits=[]
    for k,op,parity in re.findall(r'(\d+) is (added|subtracted) (?:to|from|for) each (even|odd) digit',t,re.I):
        delta=int(k)*(-1 if op.lower()=='subtracted' else 1);p=0 if parity.lower()=='even' else 1
        vals=[v+delta if orig%2==p else v for v,orig in zip(vals,original)]
        edits.append(f'{parity} digits: {delta:+d}')
    if 'ascending order' in t.lower(): vals.sort();edits.append('sort ascending')
    if 'descending order' in t.lower(): vals.sort(reverse=True);edits.append('sort descending')
    if not edits:return False
    if any(v<0 or v>9 for v in vals):return False
    steps=[f'Original digits: {", ".join(map(str,original))}. Apply {", ".join(edits)} to each original digit.',f'New digits in order: {", ".join(map(str,vals))}.']
    low=t.lower();rep=[v for v,c in collections.Counter(vals).items() if c>1]
    if 'remain unchanged' in low:
        v=sum(a==b for a,b in zip(original,vals));steps.append(f'Compare positions individually; {v} digits stay in their original position.')
    elif 'exactly twice' in low:
        pair=[x for x,c in collections.Counter(vals).items() if c==2];v=len(pair);steps.append(f'Digits occurring exactly twice: {pair}; count={v}.')
    elif 'repeated more than once' in low or 'appear more than once' in low:
        if 'sum of' in low:v=sum(rep);steps.append(f'Repeated digit values (each counted once): {rep}; sum={v}.')
        else:v=len(rep);steps.append(f'Repeated digit values: {rep}; there are {v} distinct repeated digits.')
    elif 'highest and second lowest' in low:
        vs=sorted(vals);v=vs[-1]-vs[1];steps.append(f'Highest={vs[-1]}; second lowest={vs[1]}; difference={v}.')
    elif 'greatest and smallest' in low and 'sum' in low:
        v=max(vals)+min(vals);steps.append(f'Greatest={max(vals)}, smallest={min(vals)}, sum={v}.')
    elif 'sum of all even' in low:
        vs=[v for v in vals if v%2==0];v=sum(vs);steps.append(f'Even digits={vs}; sum={v}.')
    elif 'highest and lowest' in low:
        v=max(vals)-min(vals);steps.append(f'Highest={max(vals)}, lowest={min(vals)}, difference={v}.')
    elif 'first and the last digit' in low:
        v=abs(vals[0]-vals[-1]);steps.append(f'First={vals[0]}, last={vals[-1]}; difference={v}.')
    else:
        pos=re.findall(r'(first|second|third|fourth|fifth|sixth|seventh|eighth)(?: digit)? from (?:the )?(left|right)',low)
        if not pos:return False
        vs=[vals[ordinal[p]-1 if direction=='left' else -ordinal[p]] for p,direction in pos]
        if len(vs)==1:v=vs[0]
        elif 'sum' in low:v=sum(vs)
        elif 'product' in low:v=math.prod(vs)
        elif 'difference' in low:v=abs(vs[0]-vs[1])
        else:return False
        steps.append(f'Required positions: '+', '.join(f'{p} from {direction}={x}' for (p,direction),x in zip(pos,vs))+f'. Result={v}.')
    return verified(i,'Transform the original digits according to each instruction and find the requested position or calculation.','Apply changes independently; use 1-based positions from the specified end.',steps,v)
def letter(i,t):
    t=t.replace('−','-').replace('–','-')
    triples=re.findall(r'\b([A-Z]{2,6})(?:\s+(-?\d+))? is related to ([A-Z]{2,6})(?:\s+(-?\d+))?',t)
    target=re.search(r'\b([A-Z]{2,6})(?:\s+(-?\d+))? related(?:,|\?)',t)
    if len(triples)<2 or not target:return False
    a,an,b,bn=triples[0];c,cn,d,dn=triples[1];e,en=target.groups()
    if not(len(a)==len(b)==len(c)==len(d)==len(e)):return False
    shift=lambda x,y: tuple((ord(j)-ord(k)+13)%26-13 for k,j in zip(x,y))
    shifts=shift(a,b)
    if shifts!=shift(c,d):return False
    result=''.join(chr(65+(ord(v)-65+s)%26) for v,s in zip(e,shifts))
    desc=', '.join(f'{j+1}: {s:+d}' for j,s in enumerate(shifts))
    steps=[f'{a} -> {b} gives position shifts {desc}.',f'{c} -> {d} uses the same pattern.',f'Apply to {e}: '+', '.join(f'{v}({ord(v)-64}) {s:+d} -> {w}({ord(w)-64})' for v,s,w in zip(e,shifts,result))+f'. Letters = {result}.']
    if en and an and bn and cn and dn:
        diff=int(bn)-int(an)
        if int(dn)-int(cn)!=diff:return False
        steps.append(f'Number rule: {an} -> {bn}, {cn} -> {dn}, change={diff:+d}. {en}{diff:+d}={int(en)+diff}.')
        result+=' '+str(int(en)+diff)
    return verified(i,'Find the alphabetical coding pattern in both examples, then apply it to the target.','A=1 through Z=26; wrap after Z/before A. Use the same positional shifts in both examples.',steps,result)
def direction(i,t):
    low=t.lower();first=re.search(r'(\d+)\s*(km|m)\s+towards\s+(?:the\s+)?(north|east|south|west)',low)
    if not first:
        ff=re.search(r'walks (north|east|south|west) for (\d+)\s*(km|m)',low)
        if not ff:return False
        d,dist,unit=ff.groups()
    else:dist,unit,d=first.groups()
    dnames=['north','east','south','west'];dirs=[(0,1),(1,0),(0,-1),(-1,0)]
    facing=dnames.index(d);x=dirs[facing][0]*int(dist);y=dirs[facing][1]*int(dist)
    steps=[f'Start at (0,0). Move {dist} {unit} {d} -> ({x},{y}).']
    rest=low[first.end():] if first else low[ff.end():]
    for m in re.finditer(r'\b(left|right)\b(?: turn)?[^.;]*?(?:drives|walks)(?: for)?\s+(\d+)\s*(km|m)',rest):
        side,n,u=m.groups()
        if u!=unit:return False
        facing=(facing+(-1 if side=='left' else 1))%4
        x+=dirs[facing][0]*int(n);y+=dirs[facing][1]*int(n)
        steps.append(f'Turn {side}, move {n} {unit} {dnames[facing]} -> ({x},{y}).')
    if len(steps)<2:return False
    back='again' in low or 'reach point a' in low or 'reach point y' in low or 'reach his house' in low or 'reach her house' in low
    if back:x,y=-x,-y
    dr=('north' if y>0 else 'south' if y<0 else '')+('-' if x and y else '')+('east' if x>0 else 'west' if x<0 else '')
    if not dr:return False
    distance=math.sqrt(x*x+y*y)
    a=answer(i).lower()
    if norm(dr) not in norm(a):return False
    if re.search(r'\d',a) and not math.isclose(float(re.search(r'\d+(?:\.\d+)?',a)[0]),distance):return False
    steps.append(f'{"Return displacement" if back else "Final displacement"} = ({x},{y}); direction = {dr}; shortest distance = sqrt({x*x}+{y*y}) = {f(distance)} {unit}.')
    add(i,'Track the route and determine the location or shortest return direction.','Take north=+y, east=+x, south=-y, west=-x. Each turn rotates 90 degrees relative to current facing.',*steps);return True
def eval_math(expr):
    expr=expr.replace('×','*').replace('÷','/').replace('−','-').replace('–','-').replace('x','*')
    node=ast.parse(expr.strip(),mode='eval').body
    ops={ast.Add:operator.add,ast.Sub:operator.sub,ast.Mult:operator.mul,ast.Div:operator.truediv}
    def go(node):
        if isinstance(node,ast.Constant) and isinstance(node.value,(int,float)):return F(node.value),[]
        if isinstance(node,ast.UnaryOp) and isinstance(node.op,ast.USub):
            v,s=go(node.operand);return -v,s
        if isinstance(node,ast.BinOp) and type(node.op) in ops:
            l,ls=go(node.left);r,rs=go(node.right);v=ops[type(node.op)](l,r)
            sym={'Add':'+','Sub':'-','Mult':'x','Div':'/'}[type(node.op).__name__];return v,ls+rs+[f'{f(l)} {sym} {f(r)} = {f(v)}']
        raise ValueError()
    return go(node)
def math_op(i,t):
    if 'equation' not in t.lower():return False
    s=t.replace('−','-').replace('–','-').replace('’',"'").replace('‘',"'").replace('“','"').replace('”','"').replace('×','*').replace('÷','/');maps={}
    symbols={'+':'+','-':'-','*':'*','x':'*','/':'/','addition':'+','subtraction':'-','multiplication':'*','division':'/'}
    matches=list(re.finditer(r'([0-9(][0-9A-Z+*/x() .-]*?)\s*=\s*(\?|-?\d+)',s))
    if not matches:return False
    match=matches[-1]; pre=s[:match.start()]; expression=match.group(1)+'='+match.group(2)
    if not expression: return False
    if 'interchanged' in pre:
        for a,b in re.findall(r"'?([+*/x-])'?\s+and\s+'?([+*/x-])'?\s+are interchanged",pre):
            maps[symbols[a]]=symbols[b];maps[symbols[b]]=symbols[a]
    for a,b in re.findall(r"'?([A-Z+*/x-])'?\s+(?:means|stands for)\s+'?(addition|subtraction|multiplication|division|[+*/x-])'?",pre):
        maps[symbols.get(a,a)]=symbols[b]
    expression=expression.split('?')[0]
    if '=' not in expression:return False
    expression=expression.split('=')[0].strip(' :?')
    expression=re.sub(r'^.*?[:?]\s*','',expression) if ':' in expression or '?' in expression else expression
    if maps:
        converted=''.join(maps.get(symbols.get(c,c),c) for c in expression)
    elif 'interchange' in pre:
        pair=re.findall(r'\d+',answer(i))
        if len(pair)!=2:return False
        # some questions have explicit right-side numerical target
        converted=re.sub(r'\d+',lambda x:pair[1] if x[0]==pair[0] else pair[0] if x[0]==pair[1] else x[0],expression)
    else:return False
    try:v,steps=eval_math(converted)
    except Exception:return False
    if maps:
        try:
            if v!=F(answer(i)):return False
        except Exception:return False
    else:
        right=re.search(r'=\s*(-?\d+)',t)
        if not right or v!=F(right[1]):return False
    add(i,'Apply the specified operation replacements before evaluating the expression.','BODMAS: brackets, then division and multiplication left to right, then addition and subtraction left to right.',f'Original expression: {expression}.',f'After replacement: {converted.replace("*"," x ")}.',*steps);return True
def syllogism(i,t):
    # Satisfiability over all possible Venn regions. Competitive exam convention:
    # each named class is nonempty, matching "All cats are shirts" -> some shirts are cats.
    pos=re.search(r'Statements?\s*:?\s*((?:All|Some|No)\s+.+)',t,re.I)
    if not pos:return False
    s=pos[1];idx=re.search(r'\bConclusions?\s*(?:\(I\)|:|I|1)',s,re.I)
    if not idx:return False
    def parse(x):
        return [(p.lower(),a.lower().strip(),b.lower().strip()) for p,a,b in re.findall(r'\b(All|Some|No)\s+([\w -]+?)\s+(?:are|is)\s+([\w -]+?)(?=\.|;|\n|\s+Conclusion|$)',x,re.I)]
    raw1=parse(s[:idx.start()]); raw2=parse(s[idx.start():])
    if len(raw1)<2 or len(raw2)!=2:return False
    # normalize plural/singular for ordinary nouns (only if actual equivalent appears)
    def canon(x):return x[:-3]+'y' if x.endswith('ies') else x[:-1] if x.endswith('s') and not x.endswith('ss') else x
    p1=[(p,canon(a),canon(b)) for p,a,b in raw1]; p2=[(p,canon(a),canon(b)) for p,a,b in raw2]
    terms=sorted(set(a for p,a,b in p1+p2)|set(b for p,a,b in p1+p2))
    if len(terms)>5:return False
    masks=range(1,1<<len(terms));ix={x:1<<j for j,x in enumerate(terms)}
    def meet(p,a,b,regions):
        hasab=any(r&ix[a] and r&ix[b] for r in regions)
        hasanb=any(r&ix[a] and not r&ix[b] for r in regions)
        return not hasanb if p=='all' else hasab if p=='some' else not hasab
    allowed=[r for r in masks if all(meet(p,a,b,[r]) for p,a,b in p1 if p!='some')]
    if len(allowed)>16:return False
    models=[]
    for k in range(1,1<<len(allowed)):
        rs=[r for j,r in enumerate(allowed) if k>>j&1]
        if all(any(r&ix[a] for r in rs) for a in terms) and all(meet(p,a,b,rs) for p,a,b in p1):models.append(rs)
    if not models:return False
    conclusions=[all(meet(*c,rs) for rs in models) for c in p2]
    a=answer(i).lower()
    expected=[True,True] if 'both' in a else [False,False] if 'neither' in a else [False,True] if ('(ii)' in a or 'conclusion ii' in a) else [True,False] if ('(i)' in a or 'conclusion i' in a) else None
    if expected!=conclusions:return False
    steps=[]
    for p,a,b in raw1:
        steps.append(f'Statement: {p.title()} {a} are {b}. '+(f'Place {a} entirely inside {b}.' if p=='all' else f'Keep {a} and {b} disjoint.' if p=='no' else f'At least one member belongs to both {a} and {b}.'))
    for j,((p,a,b),c,ok) in enumerate(zip(raw2,p2,conclusions),1):
        if ok: steps.append(f'Conclusion {j}: {p.title()} {a} are {b}. This is true in every Venn arrangement that satisfies the statements, so it follows.')
        else:
            bad=next(rs for rs in models if not meet(*c,rs))
            regions=['+'.join(k for k in terms if mask&ix[k]) for mask in bad]
            steps.append(f'Conclusion {j}: {p.title()} {a} are {b}. It is not forced. Example of allowed occupied regions: '+', '.join(regions)+'. This violates the conclusion, so it does not follow.')
    add(i,'Decide which conclusions must follow from the premises, not real-world facts.','Use Venn sets; only conclusions true in all allowed arrangements follow. RRB-style convention assumes mentioned classes exist.',*steps);return True

for i in range(271,541):
    t=qs[i]['q']
    for method in [digits,letter,direction,math_op,syllogism]:
        if i in out:break
        try:method(i,t)
        except (ValueError,ZeroDivisionError,IndexError,OverflowError):pass

def exact(i,meaning,rule,*steps):
    if i not in out:add(i,meaning,rule,*steps)
exact(277,'Recognize the relationship in each three-number set.','Second=first+12; third=second+24.','19+12=31 and 31+24=55; 14+12=26 and 26+24=50.','48+12=60; 60+24=84. Therefore (48,60,84).')
exact(282,'Swap the two numbers to make the equation true.','Interchange every occurrence of 4 and 5; use BODMAS.','(21x2)/3+15x4-19x5+36+7x6 = 14+60-95+36+42=57.')
exact(300,'Find how many people are right of F in a row facing north.','Number seats 1-7 from left to right.','D has 3 to left =>D=4; B is third left of D =>B=1. A and F occupy seats 2 and 3 in that order.','Remaining C,E,G in that order at 5,6,7. Final order B A F D C E G. F=3, right-side count=7-3=4.')
exact(329,'Find fourth box from bottom.','Number 6 positions from top to bottom.','H and I have four between =>positions 1 and 6. Only H above J =>H=1,J=2,I=6.','Two boxes between J and F =>F=5. C directly above G fills 3 and 4. Top-bottom H J C G F I. Fourth from bottom is C.')
exact(331,'Check both conclusions from set relationships.','All geysers are fans; no fan intersects bulbs. Under RRB convention geysers exist.','Every geyser lies inside fans, and no fan is a bulb; I: no geyser is bulb follows.','Every geyser is also a fan, so some fans are geysers (II) follows.')
exact(332,'Check two conclusions about hens, cats and shirts.','All hens and cats are subsets of shirts; two subsets need not overlap.','Hens and cats may be disjoint within shirts, so I does not follow.','Given cats exist in the exam convention, all cats are shirts means some shirts are cats; II follows.')
exact(323,'Check both conclusions from the given sets.','All corns are in cauliflowers; cauliflowers and spinaches have no overlap.','Corns cannot overlap spinaches, so no spinaches are corns follows (I).','II says some spinaches are corns, contradicting the no-overlap condition. Only I follows.')
exact(408,'Transform odd and even digits.','Add 2 to odd digits; subtract 3 from even digits.','7843651 -> 9,5,1,5,3,7,3.','Repeated values are 5 and 3, so two distinct digits repeat.')
exact(327,'Calculate difference of largest and second smallest after digit transformation.','Even digits +2; odd digits -4.','925746 -> 5,4,1,3,6,8. Sorted=1,3,4,5,6,8.','Highest 8 minus second lowest 3 = 5.')
exact(375,'Find third digit from right after transformations.','Even digits +2, odd digits -1.','4376295 -> 6,2,6,8,4,8,4.','Third from the right is 4.')
exact(455,'Count people between P4 and P6 from left of P6.','Arrange positions around circle, all facing centre. Keep left/right consistent.','P5 immediately left of P6. Two people between P1 and P6 from right of P6; slot P1 at third right. P3 between P2 and P1.','P7 immediately between P4 and P5. Order starting at P6 moving left: P6,P5,P7,P4,P1,P3,P2. Two people (P5 and P7) between P6 and P4.')
exact(424,'Trace T’s relationship to P.','Use parent and sibling relationships in the family tree.','P is Q’s daughter and Q is S’s wife, so S is P’s father. T is S’s sister.','T is P’s paternal aunt (father’s sister).')
exact(536,'Find people between D and P.','Label seven seats from left to right.','R=4; only A sits right of C =>C=6,A=7. Three people between C and Q =>Q=2.','D < B < P occupy the remaining slots 1,3,5. Order D Q B R P C A. Seats between D and P are Q,B,R: three.')
exact(338,'Find sum of digits repeated after even digits decrease by 1.','Leave odd digits as-is and subtract one from each even digit.','36719542 -> 3,5,7,1,9,5,3,1. Repeated digits are 3,5,1.','Sum=3+5+1=9.')
# Existing current-report examples with explicit rules.
exact(308,'Find letter-by-letter coding.','Shift each letter back by two, wrapping A/Z.','SPLT->QNJR and OLHP->M J F N both use -2. KHDL -> IFBJ.')
exact(459,'Find alternating coding shifts from the examples.','Shift letters +2,+2,+3,+3.','GULP->IWOS; KYRV->MAUY. OCXB -> Q E A E (X+3 wraps to A).')
exact(417,'Infer letter and number transformation.','First letter +2, second letter -4, number -8.','TJ12->VF4 and HE10->JA2. DR5 -> FN(-3).')
exact(434,'Infer letter and number transformation.','First letter +2, second letter -4, number +16.','KY1->MU17, FI8->HE24. RF3 -> TB19.')
exact(367,'Infer alternating positional shifts.','Use +4,-3,+4,-3.','UFNE->YCRB and CZVY->GWZV. KTDS->OQHP.')
exact(391,'Infer same alphabet shift.','Every letter is moved two positions backward.','JFCK->HDAI; MIFN->KGDL. PLIQ -> NJGO.')
if __name__=='__main__':
    print('covered',len(out),'reasoning',sum(271<=i<=540 for i in out),'remaining reasoning',[i for i in range(271,541) if i not in out])
    (root/'src/main/resources/archived-worked-solutions.json').write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n')
