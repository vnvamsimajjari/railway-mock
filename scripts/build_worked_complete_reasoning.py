from build_worked_ga import *
def r(i,rule,*steps):
    exact(i,'Read the stated constraints and determine the requested relationship or result.',rule,*steps)
def circle(i,people,constraints,query):
    n=len(people)
    poss=[]
    for z in itertools.permutations(people):
        if z[0]!=people[0]:continue
        p={v:j for j,v in enumerate(z)}
        if all(c(p) for c in constraints):poss.append(z)
    if not poss: print('no arrangement',i);return
    vals=set()
    for z in poss: vals.add(query(z,{v:j for j,v in enumerate(z)}))
    if len(vals)!=1 or not check(i,next(iter(vals))):print('arrangement not confirmed',i,vals);return
    exact(i,'Use the circular seating clues to determine the requested position or count.','All face centre. Write seats moving left around the ring (right is the reverse); k people between means k+1 positions.',*qs[i]['q'].split('. ')[1:-1], 'Arrangement starting from '+poss[0][0]+', moving left: '+' | '.join(poss[0])+'.',f'Apply the requested direction/count to this arrangement: {next(iter(vals))}.')
def c(a,b,k,n):return lambda p:(p[a]-p[b])%n==k%n
def gap(a,b,k,n):return lambda p:min((p[a]-p[b])%n,(p[b]-p[a])%n)==k
def nongap(a,b,k,n):return lambda p:min((p[a]-p[b])%n,(p[b]-p[a])%n)!=k
r(272,'Number positions 1 to 7 from top to bottom.','O=1; S=5, M=4. Q is two positions from M, so Q=2 or 6. P must be five positions from Q, so Q=2 and P=7. R above N gives R=3,N=6.','Order O Q R M S N P. Second below R is S.')
r(274,'Number positions top to bottom.','C=7; two boxes between E and C gives E=4. Only Q above D gives Q=1,D=2. B above S above R fills 3,5,6 in that order.','Order Q D B E S R C. Immediately above S is E.')
r(294,'Construct the family tree.','A is R’s father; R is mother of C, and D is also C’s parent. D is G’s son.','Thus R is G’s son’s wife under the family relationship convention. A is the father of G’s son’s wife.')
r(302,'North is upward on a map.','D lies south of E because E is north of D; F lies north of E. Therefore F is north of D.')
r(305,'Use seven slots from top to bottom.','W=6, T=5, U=2. V cannot be first or last. R between S and T forces S=1 and R and V in positions 3/4.','X=7. Between X=7 and T=5 is W=6, one box.')
circle(306,['H','I','J','P','Q','R','S'],[c('H','Q',2,7),c('S','R',-3,7),c('J','P',3,7),c('S','J',-1,7),nongap('I','J',1,7)],lambda z,p:(p['I']-p['Q'])%7-1)
r(310,'Compare how each four-letter group is rearranged.','GAIN becomes AIGN: positions 2,3,1,4. AIGN becomes NIAG: positions 4,2,1,3. SINE->INSE->ENIS fits same pattern.','RICE -> ICRE -> ECIR.')
r(316,'Use north and east as positive directions.','From J go north to K, east to L, north to M, east to N, then northeast to O.','Both horizontal and vertical displacement are positive: northeast.')
r(317,'Use positions 1-7 top to bottom.','R=2; S=5; D=1. Only Q below C means C=6,Q=7. B cannot be directly above S, so B=3 and E=4.','Order D R B E S C Q. Between E and Q: S,C (two).')
r(322,'Place fixed positions before relative clues.','K=5,R=2,Q=4; J directly above L must occupy 6 and 7 since other consecutive positions are unavailable.','S=1,I=3. Order S R I Q K J L. Between S and J are R,I,Q,K = four.')
r(342,'Trace spouse and sibling relationships.','M and S are E’s parents; O is M’s brother. D is O’s wife.','Thus D is S’s husband’s brother’s wife.')
r(343,'Draw disjoint sets for the two premises.','Watch and bow do not overlap; bow and tie do not overlap. Watch and tie can still overlap, so I is not guaranteed.','No watch is a bow implies no bow is a watch; II follows.')
r(350,'Letter shift -2,-4; number -16.','LL22->JH6 and CR20->AN4. GN14 -> EJ(-2).')
r(352,'North and east are positive.','P is north of Q and S is east of P, so S is northeast of Q.')
circle(354,list('CDEFGT'),[c('D','C',-3,6),gap('E','G',2,6),c('G','D',1,6),nongap('T','E',1,6)],lambda z,p:z[(p['T']-2)%6])
r(360,'Trace siblings and the next generation.','P,Q,S are siblings. X is S’s son, and T his father; S is therefore the mother in the question. X is P’s sister’s son.')
r(364,'Trace X to T, then T’s spouse.','X is F’s mother; F and T are siblings. K is T’s husband, hence X’s daughter’s husband.')
r(373,'Place fixed right-end seats, then left-side order.','E=6 and G=7. C=4 (one between C and E), D=1 (two between D and C). F,A,B fill positions 2,3,5 in that order.','Follows that A=3: four people sit to its right.')
r(377,'The archive’s mathematical symbols are partially corrupted.','The reported expression contains missing/reordered operators. Without their original positions, a unique expression cannot be evaluated.','Check the original paper before accepting the displayed key as a worked solution.')
r(382,'Number seven seats left to right.','K=3,L=7,J=5. N and I must be adjacent in that order, at 1 and 2. M cannot be adjacent to L, so M=4; O=6.','Order N I K M J O L; one person (L) sits right of O.')
r(397,'Number seven seats left to right.','K=3,L=7,J=5. P and I must be adjacent in that order at 1,2. Q cannot be adjacent to L, so Q=4 and R=6.','One person (L) sits right of R.')
r(383,'Build family tree of shared siblings.','G is sister of A; F is father of G; S is A’s parent. D is F’s daughter. Under the conventional single-parent-pair assumption, all are siblings.','Thus S is mother of D (the question does not independently specify S’s gender; the key assumes the family convention).')
r(385,'Find one common arithmetic equation for all three values.','45-80/2=5; 39-30/2=24.','45-72/2=9, so (45,72,9) fits.')
r(399,'Trace parent and sibling links.','I is father of both K and L, so K is L’s brother. L is mother of O.','K is O’s maternal uncle, mother’s brother.')
r(400,'Trace the maternal side.','X is mother of F, F and T are siblings, T is mother of K (U is K’s father).','X is K’s mother’s mother.')
r(403,'Use family tree.','X is father of D. D is mother of G, and G, I and E are siblings. D is E’s mother.','X is E’s maternal grandfather (mother’s father).')
r(413,'Swap + and /, swap - and x, then use BODMAS.','9 + 5 / 130 - 10 x 22 becomes 9 / 5 + 130 x 10 /? Check mapping: original x becomes -, original - becomes x: 9 / 5 + 130 x 10 - 22.','This evaluates to 1279.8, not 54, because the archived text appears inconsistent with the key. Recheck original operator placement before using this answer.')
r(415,'Find relation among the three whole numbers.','Third = 2 x first x second + 1. For (18,6): 2x18x6+1=217. For (21,6): 2x21x6+1=253.','For (23,4): 2x23x4+1=185.')
r(418,'The box list contains F, but the later clue names H, an unlisted box.','A valid stack must contain exactly the listed boxes.','The clue H is below G and above U cannot be applied to the roster as printed. If H is a typo for F, the intended stack may be solved, but the original paper must be checked.')
circle(419,list('LMNOQRS'),[c('N','Q',2,7),c('S','R',-3,7),c('L','M',3,7),c('S','L',-1,7),nongap('O','L',1,7)],lambda z,p:(p['O']-p['Q'])%7-1)
r(421,'Number from top to bottom.','Y=7. W above T with three boxes between =>T=W+4. V directly above W and X below it; W cannot be 1 and T cannot be 7, so W=2,T=6,V=1,X=3.','U directly above Z fill positions 4,5. Order V W X U Z T Y; second from bottom = T.')
r(422,'Each letter goes forward one place; then sort.','CENTURY -> D F O U V S Z. Sort alfabetically: D F O S U V Z. Fifth from left = U.')
circle(425,list('ABCDEFG'),[c('D','C',-2,7),gap('D','A',2,7),gap('C','B',2,7),gap('F','A',3,7),gap('E','B',2,7)],lambda z,p:(p['E']-p['G'])%7-1)
r(429,'Number positions top to bottom.','Z=7; P=4, X=1, S=2. Y above R above Q fill 3,5,6.','Order X S Y P R Q Z. Third above Q=Y.')
r(433,'Find a whole-number expression.','Middle = 2x first + 3x third. For (2,49,15), 2x2+3x15=49; (29,112,18), 58+54=112.','For (30,75,5) 60+15=75.')
circle(438,list('READING'),[c('G','E',2,7),c('D','N',-3,7),c('R','I',3,7),c('D','R',-1,7),nongap('A','R',1,7)],lambda z,p:(p['A']-p['E'])%7-1)
r(442,'Vowels move one forward, consonants one backward.','NOTFERN -> M P S E F Q M. M appears exactly twice; all others once. Count=one.')
r(448,'Label top-to-bottom positions 1-6.','S=5,U=2; V=4 (one box between U and V). T=6 directly below S; R below X gives X=1,R=3.','Order X U R V S T. Four boxes between X and T.')
r(450,'Number seats from left to right.','S=3 and Z=8. T is adjacent to S and Y. If T=4,Y=5 then U cannot lie between S and W at positions 4,5; so T=2,Y=1.','U=4,W=5; V=6 (immediate neighbour); X=7. Three people right of W.')
r(465,'Compare words alphabetically letter by letter.','All start R-O. Road (ROA-D) before Roast (ROA-S), then Robust (ROB), Rope (ROP), Router (ROU).','Order 3,1,4,5,2.')
r(466,'Number boxes 1-7 top to bottom.','B=1,C=5,L=4. D is two from L, so D=2 or 6. D must be five from K; only D=2,K=7 works. A above O fills 3,6.','B D A L C O K; second below A is C.')
r(478,'Number 1-7 from top to bottom.','L=7,M=2,H=1. O and N are three positions apart; remaining positions 3-6 require extremes 3 and 6. I immediately above G occupies 4,5. N not immediately above I =>N=6,O=3.','H M O I G N L. Fourth from bottom is I.')
circle(483,list('BCDEFGL'),[c('F','B',4,7),c('D','E',-4,7),c('G','D',-1,7),gap('C','E',1,7),gap('C','F',1,7)],lambda z,p:z[(p['L']+2)%7])
r(488,'Number boxes 1-6 top to bottom.','F=4; H two positions from F is 2 or 6. I four positions from H and above F =>H=6,I=2. B=3. G above E fills G=1,E=5.','Order G I B F E H. Four boxes between G and H.')
r(493,'Vowels move one forward, consonants one backward.','READING -> Q F B C J M F. The only letter appearing exactly twice is F.')
r(496,'Use map directions.','H is east of R; D is south of H. Therefore D is southeast of R.')
r(505,'Test both conclusions using Venn sets.','Sparrows are inside owls and no sparrow is a parrot. Owls outside the sparrow subset may overlap parrots, so I is not guaranteed.','No sparrow is a parrot is equivalent to no parrot is a sparrow. II follows.')
r(506,'Trace siblings and parent links.','F is married to R and R has son K; F is K’s father in the family convention. X is F’s brother.','X is K’s paternal uncle (father’s brother).')
circle(513,list('ABCDEFG'),[c('B','E',-3,7),c('F','B',1,7),gap('C','A',1,7),gap('C','B',1,7),nongap('G','F',1,7)],lambda z,p:(p['D']-p['G'])%7-1)
r(521,'Vowels move one forward, consonants one backward.','PERBLAD -> O F Q A K B C. No letter appears exactly twice. Count=zero.')
r(526,'Use north/east grid.','G is south of I, and I is west of J. Therefore G is southwest of J; other town clues are redundant.')
r(527,'Number boxes from top to bottom.','G=1,B=5,D=4. F is two from D =>2 or 6. F must also be five from E; F=2,E=7 (F=6 requires E=1 already occupied).','A above C fill 3 and 6. Four boxes above B.')
r(538,'Number five seats from left to right.','B=1,D=4 (two people between B and D). E=3 (second right of B). A cannot be adjacent to E, hence A=5; C=2.','Three sit to the right of C.')
r(540,'Number seven boxes from top to bottom.','E=2,B=1. Two boxes between C and E =>C=5. S immediately above Q can only occupy 6 and 7 (3 and 4 would leave 6 and 7 for D/R, but this possibility needs checking).','If S=3,Q=4, D=6,R=7 also fits stated relative relations and gives one box between B and S. If S=6,Q=7,D=3,R=4, four boxes between B and S. The archive selects four but the wording may be underdetermined; verify original.')
# Correct the independent arithmetic in Q413 by noting the actual mapping without inventing.
if 413 in out:
    out[413]['explanation']='Question meaning: Swap + with division and subtraction with multiplication.\nFormula / rule: Replace operators, then apply BODMAS.\nStep 1: The extracted expression 9 + 5 / 130 - 10 x 22 becomes 9 / 5 + 130 x 10 - 22.\nStep 2: This is 1.8 + 1300 - 22 = 1279.8, not the archived key 54. Original expression or operator order may have been corrupted; verify original paper.'
# 413 direct original parse may actually be 9 + 5 ÷ 130 − 10 × 22 = ? correct reading above.
if __name__=='__main__':
    (root/'src/main/resources/archived-worked-solutions.json').write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n')
    print('Total curated:',len(out),'Missing reasoning:',[i for i in range(271,541) if i not in out])
