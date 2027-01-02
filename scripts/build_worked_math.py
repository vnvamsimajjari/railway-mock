"""Build reviewed offline question-specific explanations for archived arithmetic."""
import json, re, math
from fractions import Fraction as F
from pathlib import Path
from datetime import date
root=Path(__file__).resolve().parents[1]
bank=json.loads((root/'src/main/resources/previous-questions.json').read_text())
qs={q['id']:q for q in bank}
out={}
def f(n):
    if isinstance(n,F):
        return str(n.numerator) if n.denominator==1 else f'{n.numerator}/{n.denominator}'
    if isinstance(n,float): return f'{n:.6f}'.rstrip('0').rstrip('.')
    return str(n)
def add(i,meaning,formula,*steps):
    assert i not in out,i
    out[i]={'stem':qs[i]['q'],'answer':qs[i]['options'][qs[i]['answer']], 'explanation':'Question meaning: '+meaning+'\nFormula / rule: '+formula+'\n'+'\n'.join(f'Step {j}: {s}' for j,s in enumerate(steps,1))}
def nums(i): return [F(s.replace(',','')) for s in re.findall(r'(?<![A-Za-z])\d[\d,]*(?:\.\d+)?',qs[i]['q'])]
def mean(i,vals,unit=''):
    t=sum(vals);add(i,'Find the average of the given values.', 'Average = total / number of values.',f"Add the values: {' + '.join(map(f,vals))} = {f(t)}.",f"Divide by {len(vals)}: {f(t)} / {len(vals)} = {f(float(t/len(vals)))} {unit}.")
def ratio_share(i,total,mults):
    L=math.lcm(*mults); parts=[L//m for m in mults]; x=F(total,sum(parts))
    add(i,'Find A’s original share when multiples of the three shares are equal.','If aA=bB=cC, A:B:C = L/a : L/b : L/c, where L is the LCM of a,b,c.',f'LCM of {mults} = {L}. Therefore A:B:C = {":".join(map(str,parts))}.',f'Total parts = {sum(parts)}. One part = {total}/{sum(parts)} = {f(x)}.',f"A’s share = {parts[0]} x {f(x)} = Rs. {f(x*parts[0])}.")
def discount(i,marked,sale):
    d=marked-sale; pct=F(d*100,marked)
    add(i,'Find percentage reduction from original marked price.','Discount = marked price (MP) - selling price (SP); discount % = discount / MP x 100.',f'Given MP = Rs. {marked}, SP = Rs. {sale}. Discount = {marked} - {sale} = Rs. {d}.',f'Discount % = {d}/{marked} x 100 = {f(float(pct))}%.')
def successive(i,mp,a,b):
    p=F(mp*(100-a),100);sp=p*(100-b)/100
    add(i,'Apply both discounts one after another, not on the same price.','Price after discount d% = original price x (100-d)/100.',f'After {a}%: {mp} x {100-a}/100 = {f(float(p))}.',f'After {b}% on reduced price: {f(float(p))} x {100-b}/100 = {f(float(sp))}.')
def hcf(i,h,l,a):
    add(i,'Find the missing positive integer given HCF, LCM and the other number.','For two positive integers: HCF x LCM = first number x second number.',f'{h} x {l} = {a} x unknown.',f'Unknown = {h*l}/{a} = {h*l//a}.')
def prime(i,a,b):
    p=[x for x in range(a,b+1) if x>1 and all(x%z for z in range(2,math.isqrt(x)+1))]
    add(i,'Count primes in the inclusive interval.','A prime has exactly two positive divisors; test divisibility by primes up to sqrt(n).',f'Check all numbers from {a} through {b}; reject even numbers and numbers divisible by smaller primes.',f'The primes are {", ".join(map(str,p))}. Count = {len(p)}.')
def div(i,n):
    answer=int(qs[i]['options'][qs[i]['answer']].replace(',','')); add(i,'Identify the option that exactly divides the given integer.','A number is divisible by d if dividing leaves remainder 0.',f'{n} = {answer} x {n//answer} + {n%answer}.',f'Remainder = {n%answer}; therefore {answer} is a divisor.')
def avg_speed(i,dist,speeds):
    times=[F(d,s) for d,s in zip(dist,speeds)]
    add(i,'Find the overall average speed, not the average of individual speeds.','Time = distance/speed. Average speed = total distance/total time.', '; '.join(f'Time {j+1} = {d}/{s} = {f(t)} h' for j,(d,s,t) in enumerate(zip(dist,speeds,times)))+'.',f'Total distance = {sum(dist)} km; total time = {f(sum(times))} h.',f'Average speed = {sum(dist)}/{f(sum(times))} = {float(F(sum(dist),sum(times))):.2f} km/h.')
def invdiff(i,total,profit,share):
    n=F(total*share,profit); m=total-n
    add(i,'Find the difference in the original capital of two partners, invested for the same time.','Profit shares have the same ratio as investments when durations are equal.',f'Second partner’s share of capital = {total} x {share}/{profit} = Rs. {f(n)}.',f'First partner = {total} - {f(n)} = Rs. {f(m)}.',f'Difference = |{f(m)} - {f(n)}| = Rs. {f(abs(m-n))}.')
def partnership(i,gap,m,n,extra,total):
    M=F(total+extra,2); N=F(total-extra,2); cap=F(n*M*gap,n*M-m*N)
    add(i,'Find M’s initial capital; contributions and investment durations are different.','Profit share is proportional to capital x months. Shares with total T and difference D: (T+D)/2 and (T-D)/2.',f'M profit = ({total}+{extra})/2 = {f(M)}; N profit = ({total}-{extra})/2 = {f(N)}.',f'Let M capital = x, N capital = x - {gap}. Then {m}x / [{n}(x-{gap})] = {f(M)}/{f(N)}.',f'Cross multiply: {f(m*N)}x = {f(n*M)}(x-{gap}). Therefore ({f(n*M)} - {f(m*N)})x = {f(n*M*gap)}.',f'x = Rs. {f(cap)}.')
def split_si(i,total,r1,r2,t):
    x=F(total*r2,r1+r2)
    add(i,f'Find the amount invested at {r1}% when both investments earn equal interest.','SI = P x R x T / 100. Equal interests over equal time give P1 x R1 = P2 x R2.',f'Let amount at {r1}% = x and at {r2}% = {total} - x.',f'{r1}x = {r2}({total}-x); ({r1}+{r2})x = {total*r2}.',f'x = {total*r2}/{r1+r2} = Rs. {f(x)}.')
def shares(i,parts,total,j,k=None):
    factor=F(total,sum(parts))
    meaning='Divide the total profit in proportion to investments made for equal periods.'
    add(i,meaning,'Individual share = total profit x individual ratio part / sum of ratio parts.',f'Total ratio = {"+".join(map(str,parts))} = {sum(parts)}; one part = {total}/{sum(parts)} = {f(factor)}.',f'First requested share = {parts[j]} x {f(factor)} = Rs. {f(parts[j]*factor)}.' if k is None else f'Difference in ratio parts = |{parts[j]} - {parts[k]}| = {abs(parts[j]-parts[k])}; profit difference = {abs(parts[j]-parts[k])} x {f(factor)} = Rs. {f(abs(parts[j]-parts[k])*factor)}.')
def avg_shift(i,n,avg,delta):
    add(i,'Find the new average after every value changes by the same amount.','New average = old average + signed change to every value.',f'Original total = {n} x {avg} = {n*avg}. Change to total = {n} x ({delta}) = {n*delta}.',f'New total = {n*avg+n*delta}; divide by {n}: new average = {avg+delta}.')
def monthly_si(i,p,r,m):
    add(i,'Find interest where the rate is per month and time is already in months.','SI = P x R x T / 100. P is principal; R is percentage per month; T is months.',f'P = {p}, R = {r}, T = {m}.',f'SI = {p} x {r} x {m}/100 = Rs. {f(F(p*r*m,100))}.')
def date_si(i,p,r,month,day,endmonth,endday):
    d=(date(2024,endmonth,endday)-date(2024,month,day)).days
    result=F(p)*F(str(r))*d/(100*366)
    add(i,'Calculate simple interest for the actual number of days between deposit and withdrawal.','SI = P x R x (days/days in year) / 100. 2024 is a leap year (366 days).',f'Elapsed time = {d} days (date of deposit excluded, withdrawal included).',f'SI = {p} x {r} x {d}/(100 x 366) = Rs. {f(result)}.')
def opposite_avg(i,a,b):
    ans=F(2*a*b,a+b);add(i,'Find average speed for an equal-distance outward and return journey.','Average speed = 2ab/(a+b), valid for equal distances.',f'a = {a}, b = {b} km/h. Total distance = 2d, time = d/{a} + d/{b}.',f'Average speed = 2 x {a} x {b}/({a}+{b}) = {f(ans)} km/h.')
def odd_even(i,n,even):
    first=2 if even else 1;last=2*n if even else 2*n-1
    add(i,'Find the mean of the first n positive consecutive even/odd numbers.','For an arithmetic sequence: average = (first term + last term)/2.',f'First = {first}; last = {last}; number of terms = {n}.',f'Average = ({first}+{last})/2 = {(first+last)//2}.')
def product_diff(i,s,p):
    a=math.isqrt(s*s-4*p)
    add(i,'Find the positive difference between two numbers using their sum and product.','(x-y)^2 = (x+y)^2 - 4xy.',f'Given x+y={s}, xy={p}. Substitute: (x-y)^2 = {s}^2 - 4 x {p} = {s*s-4*p}.',f'Positive difference = sqrt({s*s-4*p}) = {a}.')
def product_consecutive(i,p):
    n=(math.isqrt(1+4*p)-1)//2
    add(i,'Find the larger of two consecutive natural numbers.','Let smaller number be x and larger x+1; x(x+1) = product.',f'x^2+x={p}. The consecutive factors are {n} and {n+1}, since {n} x {n+1} = {p}.',f'Greater number = {n+1}.')
def ratio_product(i,p):
    y=math.isqrt(p//5); add(i,'Find the sum when the first number is five times the second.','Let second number=x, first=5x; product=5x^2.',f'5x^2 = {p}; x^2 = {p//5}; x = {y}.',f'First = {5*y}; total = {5*y}+{y} = {6*y}.')
def bridge(i,s,t):
    add(i,'Find the bridge length from speed and crossing time.','Distance = speed x time; convert minutes into hours by dividing by 60.',f'Speed = {s} km/h; time = {t}/60 h.',f'Length = {s} x {t}/60 = {f(float(F(s)*F(str(t))/60))} km.')
def car(i,s1,s2,t):
    add(i,'Both cars travel the same distance; find the second car’s time.','Distance = speed x time; time = distance/speed.',f'Distance = {s1} x {t} = {s1*t} km.',f'Second car time = {s1*t}/{s2} = {f(F(s1*t,s2))} hours.')
def original(i,p,change):
    add(i,'Recover the original value before a percentage change.','New value = original x (100+signed rate)/100.',f'New = {p}; signed change = {change}%. So {p} = original x {100+change}/100.',f'Original = {p} x 100/{100+change} = {f(float(F(p*100,100+change)))}.')
def population(i,total,males,lit,mlit):
    fem=total-males; l=F(total*lit,100); ml=F(males*mlit,100); fl=l-ml
    add(i,'Find percentage of women who are literate, not percentage of all people.','Female literacy % = (total literate - literate males)/(population - males) x 100.',f'Females = {total}-{males}={fem}; total literate = {total} x {lit}/100={f(l)}; literate males = {males} x {mlit}/100={f(ml)}.',f'Literate females = {f(l)}-{f(ml)}={f(fl)}.',f'Female literacy rate = {f(fl)}/{fem} x 100 = {f(fl*100/fem)}%.')
def two_pipe(i,a,b,c):
    r=F(1,a)+F(1,b)-F(1,c)
    add(i,'Find the emptying pipe’s time from the two filling pipes and combined time.','Work rate = 1/time. Net fill = fill rates - empty rate.',f'Empty rate = 1/{a}+1/{b}-1/{c} = {f(r)} tank/min.',f'Time = 1 / ({f(r)}) = {f(1/r)} minutes.')
def work_leave(i,a,b,t,leaver='A'):
    done=t*(F(1,a)+F(1,b)); rate=F(1,b if leaver=='A' else a)
    add(i,'Find how long the remaining worker takes after the initial joint work.','Daily work rate = 1/days; remaining work = 1 - work already done.',f'Joint daily rate = 1/{a}+1/{b} = {f(F(1,a)+F(1,b))}; work in {t} days = {f(done)}.',f'Remaining = {f(1-done)}. Worker who remains has rate {f(rate)} per day.',f'Time = {f(1-done)} / {f(rate)} = {f(float((1-done)/rate))} days.')
def menwomen(i,m,md,w,wd,M,W):
    mr=F(1,m*md);wr=F(1,w*wd);r=M*mr+W*wr
    add(i,'Combine work rates for the specified number of men and women.','One worker rate = 1/(number of workers x days). Total time = 1/combined rate.',f'One man = 1/({m} x {md}) = {f(mr)}; one woman = 1/({w} x {wd}) = {f(wr)}.',f'{M} men + {W} women rate = {M} x {f(mr)} + {W} x {f(wr)} = {f(r)}.',f'Time = 1/({f(r)}) = {f(1/r)} days.')
def anmol(i,d,more,less):
    a=2*(more+less)
    add(i,'Find Anmol’s original speed using the change in travel time.','Time = distance/speed. Doubling speed halves time.',f'Let original Anmol time = t. Nikhil time = t-{more}. When Anmol doubles speed, t/2 = t-{more}-{less}.',f't/2 = {more+less}; t = {a} hours.',f'Anmol speed = {d}/{a} = {f(F(d,a))} km/h.')
def third(i,a,b): 
    add(i,'Find x so that the first pair and second pair have the same ratio.','a:b = b:x, hence x = b^2/a.',f'{a}:{b} = {b}:x; {a}x = {b}^2 = {b*b}.',f'x = {b*b}/{a} = {f(F(b*b,a))}.')
def mean_prop(i,a,b):
    add(i,'Find the common middle term of a continued proportion.','Mean proportional x satisfies a:x=x:b, so x = sqrt(a x b).',f'x^2 = {a} x {b} = {f(a*b)}.',f'x = sqrt({f(a*b)}) = {f(math.sqrt(a*b))}.')
def interest_amount(i,si,r,t1,t2):
    p=F(si*100,r*t1); s2=p*r*t2/100
    add(i,'Recover the principal from the given interest, then find total amount for a different time.','SI = P x R x T/100; amount A = P + SI.',f'{si}=P x {r} x {t1}/100; P = {si} x 100/({r} x {t1}) = {f(p)}.',f'For {t2} years, SI = {f(p)} x {r} x {t2}/100 = {f(s2)}.',f'Amount = {f(p)}+{f(s2)} = Rs. {f(p+s2)}.')
def dojo_profit(i,dozen,sale):
    cp=F(dozen,12);p=(sale-cp)/cp*100
    add(i,'Convert the cost per dozen into cost of one item before computing profit.','Profit % = (SP - CP)/CP x 100.',f'CP per item = {dozen}/12 = {f(float(cp))}; SP per item = {sale}.',f'Profit % = ({sale}-{f(float(cp))})/{f(float(cp))} x 100 = {f(p)}%.')
def profit(i,cp,sp):
    add(i,'Find profit percentage on the original cost price.','Profit = SP-CP; Profit % = profit/CP x 100.',f'Profit = {sp}-{cp} = Rs. {sp-cp}.',f'Profit % = {sp-cp}/{cp} x 100 = {f(F((sp-cp)*100,cp))}%.')
def changed_profit(i,old,plus,minus,new):
    new=F(str(new));old=F(str(old));a=(old-new)/100;b=(1+new/100)*plus+minus;x=b/a
    add(i,'Recover the original cost price from original and changed profit rates.','SP = CP x (1+profit%/100).',f'Let original CP=x; original SP={f(1+old/100)}x.',f'New CP=x+{plus}; new SP={f(1+old/100)}x-{minus}. Given new profit {f(new)}%: {f(1+old/100)}x-{minus}={f(1+new/100)}(x+{plus}).',f'Collect x terms: {f(a)}x={f(b)}; x = Rs. {f(x)}.')
# Repeated models: data independently evaluated using rational arithmetic.
for row in [(6,11,330,110),(83,28,336,112),(171,72,432,144),(177,17,1224,136),(200,24,288,72),(201,11,495,55),(247,8,4200,168)]:hcf(*row)
for row in [(2,393,401),(7,472,486),(141,411,424),(205,476,485),(250,476,491)]:prime(*row)
for row in [(9,35200,[8,6,3]),(56,12300,[3,6,2]),(63,44200,[3,9,4]),(76,13700,[4,7,2]),(148,87400,[4,9,3]),(178,21300,[2,4,7])]:ratio_share(*row)
for i,n in [(35,889897),(55,769501),(86,630605),(128,718754023),(144,814242541),(151,488309139),(182,587407),(212,861616843),(242,327087)]:div(i,n)
for row in [(30,[40,49,56,73,38]),(159,[40,49,56,76,36]),(213,[40,49,56,74,36])]:mean(*row,'kg')
for row in [(28,[152,189,375],[38,63,75]),(123,[168,100,371],[21,20,53]),(160,[40,40,40],[40,60,120]),(168,[612,312,620],[68,39,62])]:avg_speed(*row)
for row in [(27,63300,17600,2200),(74,76800,19000,3800),(80,37100,12000,5700),(164,77600,19000,7600)]:invdiff(*row)
for row in [(45,79000,7,6,745,6705),(204,39000,4,7,508,4064),(231,17000,6,5,498,1494),(237,33000,2,7,605,1815)]:partnership(*row)
for row in [(39,21600,14,4,6),(61,22400,13,3,7),(136,21700,3,12,7),(216,21200,13,3,8)]:split_si(*row)
for row in [(40,[61,43,90],2910,1,2),(69,[1120,1320,1160],1080,2),(89,[1050,1320,1730],1230,2),(115,[58,72,20],3750,1,2),(146,[2,22,70],4700,1,2),(172,[1190,1060,1350],1640,2),(181,[60000,80000,120000],78000,2,1),(192,[8,36,76],3030,1,2),(208,[12000,8000],10000,0),(227,[16,82,2],2750,1,2),(233,[19,88,18],2200,1,2)]:shares(*row)
for row in [(15,8,45,-4),(225,8,45,-3)]:avg_shift(*row)
for row in [(54,1200,3,5),(116,1200,4,2),(226,1200,4,5)]:monthly_si(*row)
for row in [(16,4000,7.5,2,10,4,11),(110,4000,7.5,2,12,4,13),(135,4000,6.75,2,22,4,23)]:date_si(*row)
for row in [(88,20,30),(93,12,24)]:opposite_avg(*row)
for row in [(33,153,False),(57,154,False),(60,157,True),(124,172,True),(244,160,True),(263,153,True)]:odd_even(*row)
for row in [(29,27,170),(59,26,144),(197,67,1012)]:product_diff(*row)
for row in [(34,552),(48,462),(215,650)]:product_consecutive(*row)
for row in [(44,9245),(96,3645),(249,245)]:ratio_product(*row)
for row in [(10,54,1.7),(134,24,3.1),(157,75,1.4),(162,48,4.6)]:bridge(*row)
for row in [(133,42,98,14),(140,150,60,8),(175,60,96,8),(184,147,42,8)]:car(*row)
for row in [(64,2820,100),(121,2790,-7),(187,3580,60)]:original(*row)
for row in [(12,329000,209000,44,44),(23,362000,181000,47,35),(38,360000,231000,66,66),(260,350000,175000,36,22)]:population(*row)
for row in [(81,16,32,12),(111,70,30,28)]:two_pipe(*row)
for row in [(95,13,4,2,'B'),(241,12,15,4,'A'),(265,12,36,4,'A')]:work_leave(*row)
for row in [(51,4,10,3,16,5,6),(229,6,9,6,6,3,2),(266,4,18,9,8,6,3)]:menwomen(*row)
for row in [(113,30,7,8),(198,162,3,6),(243,96,6,2)]:anmol(*row)
for row in [(68,60,30),(139,25,35),(252,50,30)]:third(*row)
for row in [(161,.0009,.25),(199,24,150)]:mean_prop(*row)
for row in [(154,150,41),(169,150,17),(224,150,42)]:dojo_profit(*row)
for row in [(46,58,20,74,52.5),(85,32,20,42,27.5)]:changed_profit(*row)
for row in [(32,750,660),(209,2500,1360)]:discount(*row)
for row in [(75,1000,18,15),(77,720,10,15),(97,1200,20,15),(153,3000,15,25),(195,4000,25,20),(232,12000,15,10),(262,2000,10,5)]:successive(*row)
profit(256,500,575)
interest_amount(255,3200,10,4,6)
# Individual solutions. Each has an explicit interpretation, rule and calculation.
def m(i,a,b,*c):add(i,a,b,*c)
m(1,'Check which option is divisible by both 2 and 7.','14=2 x 7; a multiple of 14 leaves remainder zero.', '7048048 = 14 x 503432. Remainder is zero.')
m(3,'Find diagonals of a polygon whose interior-angle sum is four times exterior-angle sum.','Interior sum=(n-2)x180; exterior sum=360; diagonals=n(n-3)/2.','(n-2)x180=4x360; n-2=8; n=10.','Diagonals=10x7/2=35.')
m(4,'Find original income tax rate from relative increase and net-income reduction.','Take gross income as 100 and original tax as x.','Tax increase=0.18x; reduction in net income=0.02(100-x).','0.18x=2-0.02x; 0.20x=2; x=10%.')
m(5,'Find the ratio equivalent to 3:2.','Equivalent ratios reduce to the same fraction.','120:80 = 120/40 : 80/40 = 3:2.')
m(8,'Find faster train speed using same and opposite direction crossing.','Relative speeds = total train length / time. Faster speed=(sum of speeds+difference)/2.','Length=200+300=500 m. Difference=500/48 m/s; sum=500/20=25 m/s.','Faster speed=(25+500/48)/2 =17.70833 m/s; multiply by 18/5 =63.75 km/h.')
m(11,'Find Q’s present age from two linear relations.','Let P=p, Q=q. Translate age statements into equations.','5p-q=29, so q=5p-29. After 8 years: 5(q+8)=7(p+8)-17.','5q+40=7p+39; 5q=7p-1. Substitute 5(5p-29)=7p-1; 18p=144; p=8.','q=40-29=11 years.')
m(13,'Find time to grow investment from 1 to 27 times at compound interest.','3^3=27; each 6-year cycle triples the amount.','Number of cycles=3. Time=3 x 6=18 years.')
m(14,'Find combined discount, applying second discount to reduced amount.','Effective discount %=a+b-ab/100.','30+10-(30x10/100)=37%. Or 1500 x 0.70 x 0.90=945; (1500-945)/1500=37%.')
m(17,'Compare surface areas before and after changing sphere radius.','Sphere surface area=4 pi r^2; area ratio equals square of radius ratio.','New radius=5r; area ratio=(5r)^2:r^2=25:1.')
m(18,'Find mother’s present age given total ages and future ratio.','Let daughter=d; mother=76-d.','76-d+4=3(d+4); 80-d=3d+12; d=17.','Mother=76-17=59 years.')
m(19,'Maximize product of two coprime positive numbers with sum 41.','For fixed sum, product is maximum when integers are as close as possible.','Nearest integers are 20 and 21; their HCF=1 as consecutive integers. Product=20x21=420.')
m(20,'Calculate net percent change after a decrease and subsequent increase.','Assume initial value 100; multiply successive change factors.','100 x 0.70=70; 70 x 1.50=105. Net change=+5%.')
m(21,'Find crossing time of opposite-moving trains.','Relative speed = sum of speeds; crossing distance = sum of lengths.','Speed=36+54=90 km/h=25 m/s; length=100+150=250 m.','Time=250/25=10 s.')
m(22,'Find most frequent observation.','Mode is the value occurring most often.','2 occurs 4 times; 3 occurs 3 times; 4 twice; 5 once. Mode=2 hours.')
m(24,'Find monthly salary when remaining amount after debt and spending is 288.','Let salary = x; balance after 25% debt=0.75x.','Savings=48% of balance: 0.48 x 0.75x=288.','0.36x=288, x=800.')
m(25,'Find the volume of the hollow cylindrical material.','Volume=pi h(R^2-r^2).','=3.14 x 20 x (8^2-7^2)=3.14x20x15=942 cubic cm.')
m(26,'Find largest equal piece length without remainder.','HCF of lengths.','54=18x3, 72=18x4, 90=18x5. HCF=18 m.')
m(31,'Find first discount when the second is 10%.','SP=MP(1-x/100)(1-10/100).','32499=39250 x (1-x/100) x 0.90.','Before second discount = 32499/0.90=36110. First discount=(39250-36110)/39250 x 100=8%.')
m(36,'Find original principal from amount after half-yearly compound interest.','A=P(1+R/(100m))^(mt), m=2 periods per year.','R=8%, half-yearly rate=4%, periods=2. 10816=P(1.04)^2=P x 1.0816.','P=10816/1.0816=10000.')
m(37,'Find cost of 9 pens and 7 pencils using simultaneous equations.','Let pen cost p and pencil cost c.','7p+13c=128. 14(p-7)+10(c+2)=98 =>14p+10c=176.','Twice first minus second: 16c=80 =>c=5; 7p=63 =>p=9.','9p+7c=81+35=116.')
m(41,'Find area of parallelogram using sides and diagonal.','If diagonal and sides satisfy Pythagoras, parallelogram is rectangular; area=base x height.','12^2+9^2=144+81=225=15^2. Angle is 90 degrees. Area=12x9=108 cm^2.')
m(42,'Find minimal expression using divisibility by 9.','Digit sum must be a multiple of 9.','7+K+M+9+3=19+K+M. Thus K+M=8 or 17. Smallest choice K=0,M=8 gives 16, and all alternatives give at least 16.','The expression’s superscript is poorly extracted; K=0,M=8 gives 16 for both 4K+2M and 4K^2+2M.')
m(43,'Find common multiplier of three numbers in reduced ratio.','Numbers=3x,7x,2x; LCM=LCM(3,7,2)x; HCF=x.','LCM(3,7,2)=42; 42x=5376 =>x=128. HCF=128.')
m(47,'The archived expression is missing essential mathematical symbols.','A valid calculation requires the entire original expression.','The extracted question is incomplete, so the answer key cannot be independently checked from this text.')
m(49,'Find a missing score given weighted average.','Weighted mean=sum(weight x marks)/sum(weights).','68=(3x60+2x70+5xM)/10.','680=180+140+5M; 5M=360; M=72.')
m(50,'Find profit on the actual 800 g delivered after a 20% discount.','Profit %= (SP-actual CP)/actual CP x100.','SP charged=32x0.80=25.60; actual cost=25x0.8=20.','Profit=(25.60-20)/20 x100=28%.')
m(52,'Find girls-to-boys ratio from pencil counts.','Let girls=g, boys=g+10.','3g+2(g+10)=170; 5g=150; g=30. Boys=40.','Ratio=30:40=3:4.')
m(53,'Find dividend using divisor, quotient and remainder.','Dividend=divisor x quotient + remainder.','Divisor=3x42=126; quotient=126/9=14.','Dividend=126x14+42=1806.')
m(58,'Find quantity change when adding two quantities and removing one.','Net change = additions - removals.','3/5=0.6; 1/10=0.1. 0.6+0.4-0.1=0.9 unit increase.')
m(62,'Find sphere surface area.','Area=4 pi r^2.','4x3.14x6^2=4x3.14x36=452.16 cm^2.')
m(65,'Find total time if walking both ways.','Let one-way walking time W and driving time D.','W+D=4 h 15 min. Driving both ways is 4 h quicker, so 2D=15 min, D=7.5 min.','W=4 h 7.5 min. Both ways walking=8 h 15 min.')
m(66,'Find interest for two years from the amount after three years.','Amount=P(1+RT/100); SI=PRT/100.','5280=P(1+20x3/100)=1.6P; P=3300.','SI=3300x20x2/100=1320.')
m(67,'Find total time for equal halves at different speeds.','Time=distance/speed; each half=total/2.','First half=60/30=2 h. Second half=60/60=1 h. Total=3 h.')
m(70,'Find second discount, which is calculated on the already reduced price.','New price after d% discount = old price x (100-d)/100. Discount %=amount saved/price before discount x100.','Marked price=Rs. 1250; first discount=20%; first saving=1250x20/100=250.','Price after first discount=1250-250=1000. Final price=900; second saving=1000-900=100.','Second discount %=100/1000 x100=10%. Do not divide by 1250.')
m(71,'Find marked price given the price after a 15% discount.','SP=MP x (100-d)/100.','34340=MP x 85/100; MP=34340x100/85=40400.')
m(72,'Determine surface area after cutting a cube from a cuboid corner.','Original surface area=2(lb+bh+hl). A strictly internal corner cut of a smaller cube removes three faces and adds three equal faces.','Original area=2(10x8+8x6+10x6)=376 cm^2. The archived key uses the three-removed/three-added corner rule.','Caution: the largest cube has side 6, equal to the cuboid height, so it reaches the opposite face; actual surface area using a through-height cut is 304 cm^2. The wording and key are inconsistent.')
m(73,'Find combined cost of chairs and tables.','Let chair=c, table=t.','5c+3t=12500 and 3c+5t=15500. Add: 8c+8t=28000; c+t=3500.','2c+2t=7000.')
m(78,'Find original employee counts. Moving 28 employees from B to A changes both counts, but not the total.','Ratio 5:7 means A=5x, B=7x; equal after transfer means A+28=B-28.','After transfer, A=5x+28, B=7x-28. Since ratio is 1:1: 5x+28=7x-28.','Move terms: 56=2x; x=28. Original A=5x28=140; B=7x28=196.','Check: A becomes 168 and B becomes 168, so the final ratio is 1:1.')
m(79,'Find time to fill a tank with one-hour alternating pipes.','One hour Q fills 1/4; one hour P fills 1/8.','Two-hour cycle fills 3/8. Two cycles fill 6/8 in 4 h.','Remaining 2/8=1/4 is filled by Q in 1 h. Total=5 h.')
m(82,'Calculate overall gain based on three groups of goods.','Weighted profit % = sum of (fraction of original goods x profit rate), assuming equal unit cost.','50% sold at 37%; 30% of remaining 50%=15% at 26%; remaining 35% at -24%.','0.50x37+0.15x26-0.35x24=18.5+3.9-8.4=14%.')
m(84,'Find Ketan’s weight from three averages.','Total = average x count.','M+K+T=135; M+K=88; K+T=90. Add last two and subtract first: K=178-135=43 kg.')
m(87,'Find positive primes p and q using difference of squares.','p^2-q^2=(p-q)(p+q)=45.','Positive factor pairs of 45: (1,45),(3,15),(5,9). For (5,9), p=(9+5)/2=7,q=(9-5)/2=2.','Other pairs do not give two primes (p=23,q=22 or p=9,q=6). p+q=9.')
m(90,'Find speed required for remaining distance and time.','Distance=speed x time; speed=distance/time.','First distance=8x53=424; second time=150/50=3 h.','Remaining distance=886-424-150=312; time=17-8-3=6 h; speed=312/6=52 km/h.')
m(91,'Find sphere surface area from diameter.','r=d/2; surface area=4 pi r^2.','r=14; 4x22/7x14^2=2464 cm^2.')
m(92,'Calculate successive increase and decrease.','Take original price as 100; multiply change factors.','100 x 1.20=120; 120 x 0.75=90.','Net change=90-100=-10%, i.e. 10% decrease.')
m(94,'Find missing digit so digit sum is divisible by nine.','A number divisible by 9 has digit sum divisible by 9.','1+x+3+6=10+x. Only x=8 gives 18. Missing digit=8.')
m(98,'Find angle OPS in rectangle with diagonals intersecting at O.','Diagonals are equal and bisect each other; adjacent central angles sum to 180 degrees.','Angle POS=36 degrees (QOR is its vertically opposite angle). OP=OS, so triangle POS is isosceles.','Angle OPS=(180-36)/2=72 degrees.')
m(99,'Identify pair matching HCF and LCM.','HCF x LCM=product, and each number is a multiple of HCF.','45=15x3,75=15x5; 3 and 5 coprime. HCF=15; LCM=15x3x5=225.')
m(100,'Find effective discount when buying 1.9 kg gets 0.1 kg free, plus 15% discount.','Effective discount=(true marked cost-payment)/true marked cost x100.','Assume marked price per kg=100; 2 kg marked cost=200. Payment=1.9x100x0.85=161.50.','Effective discount=(200-161.5)/200 x100=19.25%.')
m(101,'Find notebook cost using direct proportion.','Unit price=total/quantity.','Each=135/9=15. Cost of 20=20x15=300.')
m(102,'Find train length from overtaking two walkers.','Length=(train speed-walker speed)x time. Convert speeds from km/h to m/s.','Let train speed v km/h. 9(v-2)=10(v-4); 9v-18=10v-40 =>v=22.','Length=9x(22-2)x5/18=50 m.')
m(103,'The extracted question has missing expressions.','An exact expression is needed for calculation.','No defensible working can be provided from this incomplete text; refer to the original paper.')
m(104,'Find new number of buttons sold for one rupee to convert loss to profit.','Unit SP=1/number sold per rupee; SP=CP(1+profit rate).','Old unit SP=1/6, at 45% loss =>CP=(1/6)/0.55=10/33.','New SP=10/33 x1.1=1/3 rupee; sell 3 per rupee.')
m(105,'Find LCM given ratio and HCF.','If ratio 5:6 in lowest terms, actual numbers=5h and 6h. LCM=h x5x6.','7x5x6=210.')
m(106,'Find breadth from perimeter and length relation.','Perimeter=2(l+b); l=2b+4.','56=2(3b+4); 28=3b+4; b=8 cm.')
m(107,'Find difference in present ages.','Let mother=M and daughter=d.','2M=9d+27; M=6d+9. Substitute 12d+18=9d+27; 3d=9; d=3.','M=27; difference=24 years.')
m(108,'Find surface area multiplier after radius increases 12-fold.','Area scales with square of radius.','12^2=144 times.')
m(109,'Find smallest addition that gives a multiple of 41.','Required addition=divisor-remainder, if remainder is nonzero.','16809=41x409+40. Add 1 to reach 16810=41x410.')
m(112,'Find average of remaining two numbers.','Average=total/count.','First two total=2x80=160; third=109. Remaining total=655-160-109=386.','Average=386/2=193.')
m(114,'Find number sold for same amount as cost of 25 items at 25% gain.','Let CP per article=c; SP=1.25c.','25c=x(1.25c); x=25/1.25=20.')
m(117,'Find pen price from total and other item costs.','Cost of pens=total cost-other items; unit cost=cost/quantity.','Notebook cost=20x50=1000; pencil cost=50x10=500. Pen total=3500-1500=2000; each=2000/100=20.')
m(118,'Simplify powers of the same base.','a^m / a^n x a^p = a^(m-n+p).','Exponents are -8, 3 and -19 as printed. -8-3-19=-30, not -24.','The archive answer -24 appears inconsistent with the extracted order; check original typography before treating it as verified.')
m(119,'Find remainder modulo 12 if divisible by both 4 and 3.','LCM(4,3)=12; divisible by both implies divisible by 12.','Therefore remainder=0.')
m(120,'Find original CP given changed buying and selling conditions.','SP=CP(1+profit rate).','Let CP=x; original SP=1.15x. New CP=0.75x; new SP=1.15x-294=1.30 times 0.75x.','1.15x-294=0.975x; 0.175x=294; x=1680.')
m(122,'Find area of trapezium.','Area=1/2(sum of parallel sides)x height.','(8+12)x5/2=50 cm^2.')
m(125,'Find original prices using simultaneous equations.','Let pen=p, pencil=c.','9p+9c=252 =>p+c=28. 13(p-1)+3(c+3)=100 =>13p+3c=104.','Substitute c=28-p: 10p+84=104; p=2,c=26.','10p+19c=20+494=514.')
m(126,'Find largest four-digit number leaving remainder 5 with each divisor.','N-5 must be divisible by LCM(15,12,14)=420.','Largest multiple <=9999-5=9994 is 420x23=9660.','N=9660+5=9665.')
m(127,'Find number removed when average falls by 6.','Removed value=old total-new total.','Old total=15x82=1230. New average=76, new total=14x76=1064.','Excluded=1230-1064=166.')
m(129,'Find annual simple interest rate from total percentage.','SI/P x100=R x T.','25=R x5; R=5%.')
m(130,'Find marked price after 20% discount.','SP=MP x80/100.','1800=0.8MP; MP=1800/0.8=2250.')
m(131,'Find average after tenth innings.','New average=(old total+new score)/new count.','Old total=55x9=495; plus 85=580; 580/10=58.')
m(132,'Find reduction needed to undo a 25% increase.','Percentage decrease is based on increased value.','Assume original 100, increased 125; reduce by 25. 25/125x100=20%.')
m(137,'Find reduction in surface area when joining two solid hemispheres.','Each total hemisphere area=3 pi r^2; sphere area=4 pi r^2.','Before=6 pi r^2; after=4 pi r^2. Reduction=2/6 x100=33.33%.')
m(138,'Find area of sphere given diameter.','Area=4 pi r^2=pi d^2.','d=22, so area=484 pi cm^2.')
m(142,'Find difference of two numbers using sum and linear relation.','Let smaller=s, larger=l=54-s.','3s=2l+6=108-2s+6 =>5s=114 =>s=22.8; l=31.2.','Difference=31.2-22.8=8.4.')
m(143,'Find selling price for a 14% profit after a given 12% loss.','CP=SP/(1-loss rate); target SP=CP(1+profit rate).','CP=1786.40/0.88=2030.','Target SP=2030x1.14=2314.20.')
m(145,'Find total tank fill time with outlet opened after 2 hours.','Fill rates 1/12+1/15; outlet subtracts 1/20.','Initial rate=3/20, work in 2 h=3/10. Remaining=7/10.','With outlet rate=3/20-1/20=1/10; remaining time=7 h; total=9 h.')
m(147,'Find first bicycle cost when overall gain/loss is zero.','Loss amount equals gain amount.','Let first CP=x; second=1200-x. 0.08x=0.17(1200-x).','0.25x=204; x=816.')
m(149,'Combine two ratios through common girls term.','Scale first ratio so girls counts match.','B:G=5:7=10:14. G:T=14:1. Therefore B:T=10:1.')
m(150,'Find HCF from ratios and LCM.','Numbers=19x,7x,13x; pairwise coprime, so LCM=19x7x13 times x.','LCM factor=1729; x=8645/1729=5. HCF=5.')
m(152,'Find marked price after 28% discount.','SP=MP(1-0.28)=0.72MP.','MP=3240/0.72=4500.')
m(155,'Find effective successive discounts.','Net discount=a+b-ab/100.','8+5-(8x5/100)=12.6%.')
m(156,'Find total time when waste pipe closes after 10 minutes.','Rate=1/time. Inlet rates add; outlet subtracts.','Combined=1/20+1/30-1/60=1/15; in 10 min fills 2/3.','After C closes rate=1/20+1/30=1/12; remaining 1/3 takes 4 min. Total=14 min.')
m(158,'Maximize A+B in a seven-digit number divisible by 24.','Divisible by both 3 and 8; last 3 digits divisible by 8; all digits sum divisible by 3.','Last three digits 44B =>440+B divisible by 8, so B=0 or 8. Digit sum=26+A+B, must be multiple of 3.','With B=8, A<=9 and A+8 must be 1 mod 3. Maximum A=8; A+B=16.')
m(163,'Find Ramu’s present age given age difference and past ratio.','Let Keeran=k, Ramu=k+8.','Seven years ago: k+8-7=3(k-7). k+1=3k-21 =>2k=22; k=11.','Ramu=19 years.')
m(165,'Find change in mean caused by one number changing.','Change in mean=change in total/count.','Total increases by 20-10=10; divide by 5=2. Mean increases by 2.')
m(166,'Find two numbers with given sum and LCM.','Test factors of LCM whose sum equals 121 and LCM is 264.','88+33=121; HCF(88,33)=11; LCM=88x33/11=264. Therefore 88 and 33.')
m(167,'Find smallest addition making number divisible by 76.','Addition=divisor-remainder.','19964=76x262+52; add 76-52=24, yielding 19988.')
m(170,'Find corresponding simple interest from compound interest.','CI for two years=P[(1+R/100)^2-1]; SI=PRT/100.','220.5=P(1.1^2-1)=0.21P; P=1050.','SI=1050x10x2/100=210.')
m(173,'Find total compound amount after two years.','A=P(1+R/100)^T.','A=4000(1.10)^2=4000x1.21=4840.')
m(174,'Equate volumes when a solid cylinder is recast as a hollow one.','Solid volume=pi r^2h; hollow volume=pi(R^2-r^2)h.','Original=pi x36x14. New height=7; outer radius R=2r; 7pi(4r^2-r^2)=504pi.','21r^2=504; r^2=24, r=2sqrt(6). R=4sqrt(6) cm.')
m(176,'Find original train speed from the difference between two delays.','Extra time on slowed segment = d/(3v/4)-d/v=d/(3v).','If slowdown starts 24 km later, delay drops by 10 min=1/6 h.','24/(3v)=1/6 =>v=48 km/h.')
m(179,'Arrange ratios in increasing numerical order.','Compare each ratio as a decimal or by cross multiplication.','11/15=0.7333; 23/55=0.4182; 32/33=0.9697; 4/11=0.3636; 26/35=0.7429.','Ascending: 4:11, 23:55, 11:15, 26:35, 32:33.')
m(180,'Find sum of two consecutive even numbers whose squares sum to 1684.','Let numbers x and x+2.','x^2+(x+2)^2=1684. 28^2+30^2=784+900=1684.','Sum=28+30=58.')
m(183,'Find missing observation from average.','Sum=mean x count.','Total=15x5=75; known sum=7+11+15+23=56; x=75-56=19.')
m(185,'Calculate combined average of all 33 matches.','Weighted average=(n1a1+n2a2)/(n1+n2).','Total=23x44+10x14=1012+140=1152; divide 33 =>34.91.')
m(186,'Find effective unit price with fifth pen half price.','Effective price=amount paid / total quantity received.','Payment=4x47+0.5x47=188+23.50=211.50; divide by 5=42.30.')
m(188,'Find profit caused by selling 50 g as 60 g at cost-price rate.','Profit %= (charged weight-actual weight)/actual weight x100.','Payment covers 60 g; actual cost for 50 g. (60-50)/50x100=20%.')
m(189,'Find water volume filling 80% of sphere.','Volume=4/3 pi r^3.','Sphere volume=4/3 x pi x 2^3=32pi/3. Water=0.8 x32pi/3=approximately 26.81 cubic m. Rounded=27.')
m(190,'Find new price after 30% decrease and 15% increase.','Multiply successive price factors.','800x0.70=560; 560x1.15=644.')
m(191,'Simplify using BODMAS.','Brackets first, then multiplication, addition and division.','3-6=-3; 9x(-3)=-27; 30-27=3. 954/3=318.')
m(193,'Find the option not divisible by 88.','Divisibility requires remainder zero.','1058=88x12+2. Remainder=2, so not divisible.')
m(194,'Find distance of slower car in the same time.','For equal times, distance ratio equals speed ratio.','Faster distance=140 corresponds to 7 parts; one part=140/7=20. Slower distance=5x20=100 km.')
m(196,'Find time to fill one fourth of tank when all taps open.','Net rate=1/4+1/9-1/9=1/4 tank per hour.','Time=work/rate=(1/4)/(1/4)=1 hour.')
m(202,'Calculate profit for three proportions of same-cost goods.','Weighted profit rate=sum(fraction x signed rate).','50% at 36%; 40% of remainder 50%=20% at 14%; remaining 30% at -21%.','0.5x36+0.2x14-0.3x21=18+2.8-6.3=14.5%.')
m(203,'Find cost of 11 pens and 8 pencils from simultaneous equations.','Let original pen=p and pencil=c.','2p+15c=286. 17(p-4)+3(c+2)=128 =>17p+3c=190.','Five times second minus first: 83p=664, p=8; c=(286-16)/15=18.','11p+8c=88+144=232.')
m(206,'Find median of 15 observations.','Sort observations; for odd n, middle position=(n+1)/2.','Sorted: 38,39,41,42,44,45,46,47,48,49,50,52,53,55,60.','8th number=47 minutes.')
m(207,'Find percentage increase in sphere area after a 20% radius increase.','Area proportional to r^2.','New/old area=(1.2)^2=1.44; increase=(1.44-1)x100=44%.')
m(210,'Find profit when purchasing 20 kg for 1000 and selling at 55/kg.','Total SP=quantity x rate; profit %=(SP-CP)/CP x100.','SP=20x55=1100; profit=100; profit %=100/1000x100=10%.')
m(211,'Find P’s present age using combined ages and past ratio.','Let P=p, Q=46-p.','Two years ago: p-2=2(46-p-2)=88-2p. 3p=90; p=30.')
m(214,'Find smaller number when product and difference are known.','Mean proportional=sqrt(product).','Product=30^2=900. Let smaller x, greater x+45. x(x+45)=900.','15x60=900 and 60-15=45; smaller=15.')
m(217,'Simplify exponent expression.','For same base, divide by subtracting exponents, multiply by adding.','-17-9+(-15)=-41, not -35. The extracted superscript placement and key differ. Check the original paper.')
m(218,'Find speed required for same distance in shorter time.','Distance=speed x time, target speed=distance/target time.','28x20=560 km; 560/14=40 km/h.')
m(219,'Find profit share given different amounts and durations.','Capital-weight=investment x months; share=total profit x weight/total weight.','Sharma=4000x6=24000; Gupta=8000x8=64000; Sinha=6000x8=48000. Total=136000.','Gupta=34000x64000/136000=16000.')
m(220,'Find principal for a known simple-interest amount.','A=P(1+RT/100).','2400=P(1+4x5/100)=1.2P; P=2000.')
m(221,'Find B’s present age from ratio and A’s future age.','Let A=4x, B=5x.','A now=32-8=24; 4x=24 =>x=6. B=5x6=30.')
m(222,'Find minimum square tiles with no cutting.','Largest tile side=HCF of length and width in common units.','1215 cm and 1134 cm have HCF 81 cm. Thus 15 tiles by 14 tiles. Total=210.')
m(223,'Identify a correct quadrilateral classification.','A rhombus has four equal sides and opposite sides parallel.','Every rhombus is a parallelogram, and every square is a rhombus. Not all parallelograms have equal diagonals. Statement (iii) is true.')
m(228,'Find total profit given ratio and difference.','One ratio part = difference/(largest part-smallest part).','Given difference 36846: (13-3)x=36846 =>x=3684.6. Total parts=13+3+9=25.','Total profit=25x3684.6=92115.')
m(230,'Find time for 70000 to grow to 74263 with annual compound interest.','A=P(1+R/100)^T.','74263/70000=1.0609. Since 1.03^2=1.0609, T=2 years.')
m(234,'Calculate combined average across two groups of matches.','Weighted average=(n1a1+n2a2)/(n1+n2).','23x41=943; 10x16=160; total=1103. 1103/33=33.4242, rounded to two decimal places=33.42.')
m(235,'Find greatest common divisor of three numbers.','HCF is greatest number dividing all three without remainder.','gcd(75,105)=15; gcd(15,150)=15.')
m(236,'Find weighted test average.','Weighted average=sum(score x weight)/sum(weights).','(75x2+80x3+90x5)/(2+3+5)=(150+240+450)/10=84.')
m(238,'Find Q’s age from present and future relations.','Let P=p, Q=q.','4p-q=41 =>q=4p-41. After 10: 3(q+10)=7(p+10)-33.','3q=7p+7; substitute 12p-123=7p+7; 5p=130; p=26. Q=104-41=63.')
m(239,'Find total days when P leaves after 4 days.','Daily rates add; remaining work divided by remaining rate.','1/14+1/21+1/42=6/42=1/7. In 4 days, 4/7 done.','Remaining 3/7; Q+R=1/21+1/42=1/14. Time=(3/7)/(1/14)=6 days. Total=10.')
m(240,'Find least beneficial scheme for 8 toys.','Assume each toy marked 100; compare total payments.','A: 800x0.5x0.84=336; B: 800x0.51x0.92x0.87=326.5632.','C: 6x65+2x55=500; D: 4x100=400. C costs most, hence least beneficial.')
m(245,'Find overall sales per employee across unequal branch sizes.','Weighted average=total sales/total employees.','Total=40x120000+30x180000+30x150000=14700000; employees=100.','Average=147000.')
m(246,'Find Vikas amount after specified deductions.','Subtract all deductions before dividing remaining total by ratio.','Remaining total=1472-25-52-18=1377; parts=15+19+17=51; one part=27.','Vikas=17x27=459.')
m(248,'Find age of new student.','New student age=new group total-old group total.','Old total=7x17=119; new total=8x18=144. New student=25.')
m(251,'Find compound growth time to 27 times if tripling in 15 years.','27=3^3, so three tripling periods.','Time=3x15=45 years.')
m(253,'Find original cost using two simultaneous equations.','Let pen=p, pencil=c.','10p+3c=129; 8(p-6)+2(c+9)=72 =>8p+2c=102, 4p+c=51.','Substitute c=51-4p: 10p+153-12p=129 =>p=12,c=3.','9p+16c=108+48=156.')
m(254,'Find ratio of first to second number.','Let first=a, second=b; equate fractions.','40/100 a=2/7 b. (2/5)a=(2/7)b =>a/b=5/7. Ratio 5:7.')
m(257,'Compare single discount to two successive discounts.','Effective discount=a+b-ab/100.','Option 1: 30% of 8000=2400; option 2: 20+15-3=32%, discount=2560.','Option 2 saves 2560-2400=160 more.')
m(258,'Find effective discount when buying 3 and receiving 1 free.','Discount=free units/total units x100.','Total=4 items, 1 free; effective discount=1/4x100=25%.')
m(259,'Find selling price after two successive profits.','Multiply initial cost by both profit factors.','200x1.10=220; 220x1.15=253.')
m(261,'Find numbers with sum 80 and LCM 558.','Both are factors of the LCM; check product/HCF.','18+62=80; HCF=2; LCM=18x62/2=558. Therefore 18 and 62.')
m(264,'Find compound growth time from threefold to ninefold.','9=3^2.','Two 16-year tripling periods=32 years.')
m(267,'Find combined growth percentage.','Net increase=a+b+ab/100.','18+22+18x22/100=40+3.96=43.96%.')
m(268,'Find profit on milk diluted by water with 50% markup.','Assume water adds no cost. Profit %= (revenue-cost)/cost x100.','Take milk CP=Rs. 1/litre, cost=8; total 10 litres sold at 1.5/litre=15.','Profit=7; 7/8x100=87.5%.')
m(269,'Find A runs combining two ratios.','Make B common; distribute total in combined ratio.','A:B=15:17 multiply by 14 =>210:238. B:C=14:19 multiply by 17 =>238:323.','Total parts=771; each part=1542/771=2. A=210x2=420.')
m(270,'Find first-to-second ratio from percentage equality.','Let a be first, b second; solve coefficient equality.','43/100 a=2/9 b. Cross multiply: 387a=200b. Ratio a:b=200:387.')
if __name__=='__main__':
    missing=[i for i in range(1,271) if i not in out]
    print('math covered',len(out),'missing',missing)
    (root/'src/main/resources/archived-worked-solutions.json').write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n')
