from build_worked_reasoning import *
def seating(i,t):
    m=re.search(r'(?:[A-Z]\d*)(?:\s*,\s*[A-Z]\d*)+(?:\s*,?\s+and\s+[A-Z]\d*)',t)
    if not m:return False
    people=re.findall(r'[A-Z]\d*',m[0]);n=len(people)
    if len(set(people))!=n or n>8:return False
    boxes='boxes' in t[:m.start()].lower() or 'boxes are kept' in t.lower()
    circ='circular' in t.lower(); direction='left clockwise' if circ else 'top to bottom' if boxes else 'left to right'
    pos=lambda seq,p:seq.index(p)
    pieces=re.split(r'\.\s*',t[m.end():].strip(' ,'))
    if len(pieces)<3:return False
    intro=pieces[0];clues=pieces[1:-1];question=pieces[-1].strip()
    if not question.endswith('?'):return False
    kw=r'([A-Z]\d*)'; nn=r'(\d+|one|two|three|four|five|six|seven|first|second|third|fourth|fifth|sixth|seventh|immediate)'
    def count(x):return 1 if x.lower()=='immediate' else num(x)
    def delta(a,b,dr):
        return ((a-b) if dr in ('left','above','before') and circ else (b-a) if circ else (b-a) if dr in ('left','above','before') else (a-b))
    def dis(a,b,dr=None):
        if circ:
            d=abs(a-b);return min(d,n-d) if dr is None else ( (b-a)%n if dr=='left' else (a-b)%n )
        return abs(a-b)
    def parse(c):
        c=c.strip()
        if not c:return None
        # Count from fixed end: only N boxes/people above/below/left/right.
        ma=re.search(r'(?:Only|Exactly|No)\s+(?:(\w+)\s+)?(?:boxes?|people|persons?|person|one)\s+(?:are |is )?(?:kept |sits? )?(?:to the )?(above|below|left|right)(?: of)?\s+'+kw+r'\b',c,re.I)
        if ma and ma[3] in people:
            k=count(ma[1]) if ma[1] else 0
            if c.startswith('No'):k=0
            if k is None:return None
            side=ma[2];p=ma[3];return lambda z,side=side,p=p,k=k:(pos(z,p) if side in ('above','left') else n-1-pos(z,p))==k
        ma=re.search(r'Only '+kw+r' (?:is kept|sits) (?:immediately )?(?:to the )?(above|below|left|right)(?: of)? '+kw+r'\b',c)
        if ma:
            a,dr,b=ma.groups();return lambda z,a=a,b=b,dr=dr:(pos(z,a)==0 and pos(z,b)==1) if dr in ('above','left') else(pos(z,a)==n-1 and pos(z,b)==n-2)
        ma=re.search(r'(?:Only |Exactly |There are exactly )?'+nn+r' (?:boxes?|people|person[s]?) (?:are )?(?:kept |sit |sitting )?between '+kw+r' and '+kw+r'(?: when (?:counted|checked) from (?:the )?(left|right) of '+kw+r')?',c,re.I)
        if ma and all(x in people for x in ma.groups()[1:3]):
            k,a,b,dr,origin=ma.groups();k=count(k)
            if k is None:return None
            if dr:
                other=b if origin==a else a
                return lambda z,k=k,dr=dr,o=origin,x=other:dis(pos(z,o),pos(z,x),dr)==k+1
            return lambda z,k=k,a=a,b=b:dis(pos(z,a),pos(z,b))==k+1
        ma=re.search(r'Only '+kw+r' is kept between '+kw+r' and '+kw,c)
        if ma:
            x,a,b=ma.groups();return lambda z,x=x,a=a,b=b:abs(pos(z,a)-pos(z,b))==2 and 2*pos(z,x)==pos(z,a)+pos(z,b)
        ma=re.search(kw+r' (?:is sitting|sits|is kept) immediately between '+kw+r' and '+kw,c)
        if ma:
            x,a,b=ma.groups();return lambda z,x=x,a=a,b=b:dis(pos(z,x),pos(z,a))==1 and dis(pos(z,x),pos(z,b))==1
        ma=re.search(kw+r' (?:is (?:an|the) |is )?immediate neighbou?r of '+kw+r' (?:as well as|and) '+kw,c)
        if ma:
            x,a,b=ma.groups();return lambda z,x=x,a=a,b=b:dis(pos(z,x),pos(z,a))==1 and dis(pos(z,x),pos(z,b))==1
        ma=re.search(kw+r' and '+kw+r' are immediate neighbou?rs? of '+kw,c)
        if ma:
            a,b,x=ma.groups();return lambda z,x=x,a=a,b=b:dis(pos(z,x),pos(z,a))==1 and dis(pos(z,x),pos(z,b))==1
        ma=re.search(kw+r' (?:is|sits) (not )?(?:an )?immediate neighbou?r of '+kw+r'(?: or '+kw+r')?',c)
        if ma:
            x,neg,a,b=ma.groups();return lambda z,x=x,a=a,b=b,neg=neg:all((dis(pos(z,x),pos(z,p))!=1 if neg else dis(pos(z,x),pos(z,p))==1) for p in [a,b] if p)
        ma=re.search(kw+r' (?:is kept |is placed |sits |is sitting |is seated )(?:at (?:the )?)?(?:the )?(?:'+nn+r' (?:position )?from (?:the )?(?:extreme )?(top|bottom|left|right)|(?:extreme )?(topmost|bottommost|left|right)(?: end| position))',c,re.I)
        if ma and ma[1] in people:
            p,k,dr,end=ma.groups();k=count(k) if k else 1
            if k is None:return None
            which=dr or end;idx=k-1 if which.lower() in ('top','topmost','left') else n-k
            return lambda z,p=p,idx=idx:pos(z,p)==idx
        ma=re.search(kw+r' is kept neither at the top nor at the bottom',c)
        if ma:return lambda z,p=ma[1]:0<pos(z,p)<n-1
        ma=re.search(kw+r' is not kept at the '+nn+r' position from the (top|bottom)',c)
        if ma:
            p,numstr,dr=ma.groups();k=count(numstr)
            return lambda z,p=p,idx=k-1 if dr=='top' else n-k:pos(z,p)!=idx
        ma=re.search(kw+r' (?:is |sits )(?:(?:not )?kept |seated |sitting )?(?:to the )?(immediately|immediate|first|second|third|fourth|fifth) (?:to (?:the )?)?(left|right|above|below)(?: of)? '+kw,c)
        if ma:
            a,numstr,dr,b=ma.groups();k=1 if numstr=='immediately' else count(numstr);neg='not kept' in c
            def rel(z,a=a,b=b,k=k,dr=dr,neg=neg):
                diff=pos(z,a)-pos(z,b)
                expected=k if dr in ('below','right') and not circ or dr=='left' and circ else -k
                valid=diff%n==expected%n if circ else diff==expected
                return not valid if neg else valid
            return rel
        # relative positions unconstrained gaps (combine all in clause)
        sx=re.match(kw,c)
        if sx:
            p=sx[1]
            pairs=re.findall(r'(above|below|before|after|left of|right of)\s+'+kw,c)
            if pairs and all(q in people for dr,q in pairs):
                return lambda z,p=p,pairs=pairs:all((pos(z,p)<pos(z,q)) if dr in ('above','before','left of') else (pos(z,p)>pos(z,q)) for dr,q in pairs)
        return None
    constraints=[]
    for clue in clues:
        # split compound W is ... and immediately below T
        if re.search(r' and immediately (?:above|below)',clue):
            a,b=clue.split(' and immediately ',1);p=a.split()[0]
            for x in [a,p+' is kept immediately '+b]:
                fn=parse(x)
                if fn is None:return False
                constraints.append(fn)
        else:
            fn=parse(clue)
            if fn is None:return False
            constraints.append(fn)
    arrs=[z for z in itertools.permutations(people) if (not circ or z[0]==people[0]) and all(c(z) for c in constraints)]
    if not arrs:return False
    def get(z):
        # How many between, directional from specified reference
        m=re.search(r'How many (?:boxes|people) (?:are kept|are sitting|sit|are) between '+kw+r' and '+kw+r'(?: when (?:counted|checked) from (?:the )?(left|right) of '+kw+r')?',question)
        if m:
            a,b,dr,o=m.groups()
            if dr:
                target=b if o==a else a;return dis(pos(z,o),pos(z,target),dr)-1
            return dis(pos(z,a),pos(z,b))-1
        m=re.search(r'How many (?:boxes|people) (?:are kept|sit|are sitting) (?:to the )?(left|right|above|below)(?: of)? '+kw,question)
        if m:
            dr,p=m.groups();return pos(z,p) if dr in ('left','above') else n-1-pos(z,p)
        m=re.search(r'(?:Which box is kept|Who sits|Who is sitting) (?:at (?:the )?)?(?:the )?(first|second|third|fourth|fifth|sixth|seventh|immediately|immediate)(?: position)? (?:to the )?(?:from the (top|bottom|left|right)|(above|below|left of|right of) '+kw+r')',question)
        if m:
            k,edge,dr,p=m.groups();k=1 if k=='immediately' else count(k)
            if edge:return z[k-1 if edge in ('top','left') else n-k]
            delta=k if dr in ('below','right of') and not circ or dr=='left of' and circ else -k
            j=pos(z,p)+delta
            return z[j%n] if circ else z[j] if 0<=j<n else None
        m=re.search(r'Who (?:is sitting|sits) immediately between '+kw+r' and '+kw,question)
        if m:
            a,b=m.groups();vs=[x for x in z if dis(pos(z,x),pos(z,a))==1 and dis(pos(z,x),pos(z,b))==1];return vs[0] if len(vs)==1 else None
        m=re.search(r'Who sits at the (leftmost|rightmost) end',question)
        if m:return z[0 if m[1]=='leftmost' else -1]
        return None
    values={get(z) for z in arrs}
    if len(values)!=1 or None in values:return False
    v=values.pop()
    if not check(i,v):return False
    # Show each clue in the solved seating rather than just citing the key.
    z=arrs[0];steps=[f'Number {n} positions {direction}. Place fixed clues first and enforce each remaining relative clue.']
    steps.extend(clues)
    steps.append(f'A valid arrangement ({direction}): '+ ' | '.join(z)+'.')
    if len(arrs)>1:steps.append(f'{len(arrs)} arrangements satisfy the clues; each yields the same requested value.')
    steps.append(f'Using this arrangement, {question} Answer: {v}.')
    add(i,'Solve all positional clues then read the requested seat, box or count.','Use numbered positions; an immediate neighbour is one position away; k between means k+1 steps. For a circle, use left clockwise/right anticlockwise facing centre.',*steps);return True
def pairs(i,t):
    if not ('whole numbers' in t.lower() or 'number-pairs' in t.lower()):return False
    tail=t[t.rfind('allowed.')+8:] if 'allowed.' in t else t[t.rfind('allowed')+7:]
    tail=tail.strip(' ).')
    values=list(map(int,re.findall(r'-?\d+',tail)))
    opts=[tuple(map(int,re.findall(r'-?\d+',a))) for a in qs[i]['options']]
    if not opts or len(set(map(len,opts)))!=1:return False
    n=len(opts[0])
    if n not in (2,3) or len(values)!=2*n:return False
    examples=[tuple(values[:n]),tuple(values[n:])]
    candidates=[]
    if n==2:
        for mul in range(1,13):
            for sign in (1,-1):
                d=examples[0][1]-sign*mul*examples[0][0]
                if abs(d)<=150:candidates.append((f'second={sign*mul} x first {d:+d}',lambda a,b,k=sign*mul,d=d:b==k*a+d))
        for den in range(2,13):
            candidates.append((f'second=first/{den}',lambda a,b,k=den:a==b*k))
        d=examples[0][1]-examples[0][0]**2
        if abs(d)<=30:candidates.append((f'second=first^2 {d:+d}',lambda a,b,d=d:b==a*a+d))
    else:
        for j in range(3):
            a,b=[k for k in range(3) if k!=j]
            for func,label in [(lambda x,y:x+y,'+'),(lambda x,y:x-y,'-'),(lambda x,y:y-x,'reverse minus'),(lambda x,y:x*y,'x'),(lambda x,y:2*x+y,'2(first operand) +'),(lambda x,y:x+2*y,'+ 2(second operand)'),(lambda x,y:2*(x+y),'2 times sum')]:
                d=examples[0][j]-func(examples[0][a],examples[0][b])
                if abs(d)<=50:candidates.append((f'position {j+1} = position {a+1} {label} position {b+1} {d:+d}',lambda *x,j=j,a=a,b=b,d=d,func=func:x[j]==func(x[a],x[b])+d))
    for label,fn in candidates:
        if all(fn(*x) for x in examples):
            inds=[j for j,opt in enumerate(opts) if fn(*opt)]
            if inds==[qs[i]['answer']]:
                add(i,'Identify a whole-number relationship that fits both example sets and one option.','Apply the same arithmetic rule to every set, without splitting digits.',f'Rule: {label}.',f'Both examples {examples[0]} and {examples[1]} satisfy it.',f'Test the four options: only {opts[inds[0]]} satisfies this rule.');return True
    return False
for i in range(271,541):
    if i in out:continue
    for method in [seating,pairs]:
        try:
            if method(i,qs[i]['q']):break
        except (ValueError,ZeroDivisionError,IndexError,TypeError):pass
print('covered',len(out),'remaining reasoning',[i for i in range(271,541) if i not in out])
if __name__=='__main__':
    (root/'src/main/resources/archived-worked-solutions.json').write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n')
