package com.rrb.practice;
import java.util.*;
/** Original syllabus-style templates with computed answer keys; no network dependency. */
final class LocalQuestionFactory {
    private final Random r;
    LocalQuestionFactory(Random r){this.r=r;}
    private int n(int lo,int hi){return lo+r.nextInt(hi-lo+1);}
    private Question choice(String section,String topic,String stem,String correct,List<String> distractors,String hint,String explanation){
        var options=new ArrayList<String>();options.add(correct);
        for(String d:distractors)if(!options.contains(d)&&options.size()<4)options.add(d);
        if(options.size()!=4)throw new IllegalArgumentException("Four unique choices required");
        Collections.shuffle(options,r);return new Question(0,section,topic,stem,options,options.indexOf(correct),hint,explanation);
    }
    private Question num(String section,String topic,String stem,long answer,String unit,String hint,String explanation){
        long step=Math.max(1,Math.abs(answer)/10),offset=n(1,3)*step;
        var wrong=new ArrayList<String>();for(long x:new long[]{answer+offset,answer+2*offset,answer>offset?answer-offset:answer+3*offset})wrong.add(x+unit);
        return choice(section,topic,stem,answer+unit,wrong,hint,explanation);
    }
    Question math(int model,int level){
        String s="Mathematics";int a=n(3+level,12+level*10),b=n(2,10+level),c=n(2,9),p=5*n(2,5+level),q=5*n(1,4+level);
        return switch(model%15){
            case 0->{int cost=100*a,sp=cost*(100+p)/100;if(level>1){int marked=100*(100+p)*a;int sale=marked*(100-q)/100;int cp=10000*a;int profit=100*(sale-cp)/cp;if((sale-cp)*100%cp==0&&profit>0)yield num(s,"Profit and loss","A shop marks an item costing ₹"+cp+" at ₹"+marked+" and offers "+q+"% discount. Find its actual profit percentage.",profit,"%","Apply the discount first. Profit % = (SP−CP)/CP × 100.","SP = ₹"+sale+"; profit = ("+sale+"−"+cp+")/"+cp+" × 100 = "+profit+"%.");}yield num(s,"Profit and loss","An article costs ₹"+cost+" and is sold for ₹"+sp+". Find the profit percentage.",p,"%","Profit % = (SP − CP)/CP × 100; SP = selling price, CP = cost price.","("+sp+" − "+cost+")/"+cost+" × 100 = "+p+"%.");}
            case 1->{int principal=100*a,rate=n(4,15),years=n(1,level+2),si=principal*rate*years/100;yield num(s,"Simple interest","Find simple interest on ₹"+principal+" at "+rate+"% per annum for "+years+" years.",si,"","SI = P × R × T / 100; P principal, R annual rate, T years.","SI = "+principal+" × "+rate+" × "+years+"/100 = ₹"+si+".");}
            case 2->{int principal=10000*b,rate=n(2,10),ci=principal*((100+rate)*(100+rate)-10000)/10000;yield num(s,"Compound interest","Find the compound interest on ₹"+principal+" for 2 years at "+rate+"% per annum, compounded annually.",ci,"","CI = P[(1+R/100)^T−1]. P principal, R annual rate, T time in years.","CI = "+principal+" × [("+ (100+rate)+"/100)^2−1] = ₹"+ci+".");}
            case 3->{int total=100*a;yield num(s,"Percentage","A student scores "+total*p/100+" marks out of "+total+". What percentage did the student score?",p,"%","Percentage = marks obtained ÷ total marks × 100.","("+total*p/100+"/"+total+") × 100 = "+p+"%.");}
            case 4->{int x=a*c,y=b*c;yield num(s,"Ratio and proportion","Two quantities are in the ratio "+a+":"+b+". Their sum is "+(x+y)+". Find the first quantity.",x,"","First share = total × first ratio term ÷ sum of ratio terms.","("+x+" + "+y+") × "+a+"/("+a+" + "+b+") = "+x+".");}
            case 5->{int x=2*a,y=2*b;yield num(s,"Average","The average of "+x+", "+y+" and a third number is "+(x+y+a+b)/3+". If the average is exact, find the third number.",a+b,"","Total = average × number of items; subtract the known numbers.","3 × "+(a+b)+" − "+x+" − "+y+" = "+(a+b)+".");}
            case 6->{int days=2*a;if(level>1){int x=6*a,y=3*a;yield num(s,"Time and work","A completes work in "+x+" days; B completes it in "+y+" days. How many days do they take together?",2*a," days","Combined time = A×B/(A+B).","("+x+" × "+y+")/("+x+" + "+y+") = "+2*a+" days.");}yield num(s,"Time and work","A can finish a job in "+days+" days and B in "+days+" days. How many days do they take working together?",a," days","Combined rate = 1/A + 1/B. Time is reciprocal of the rate.","1/(1/"+days+" + 1/"+days+") = "+a+" days.");}
            case 7->{int speed=5*a,time=n(2,5+level);if(level>1){int stop=n(1,3),journey=time+stop,dist=speed*journey*time;yield num(s,"Average speed","A bus covers "+dist+" km in "+time+" hours of driving and stops for "+stop+" hours. What is the average speed including the stop?",speed*time," km/h","Overall average speed = total distance ÷ total elapsed time including stops.",""+dist+" ÷ ("+time+" + "+stop+") = "+speed*time+" km/h.");}yield num(s,"Time and distance","A bus covers "+speed*time+" km in "+time+" hours at constant speed. Find its average speed.",speed," km/h","Speed = distance ÷ time.",""+speed*time+" ÷ "+time+" = "+speed+" km/h.");}
            case 8->{int len=2*a,width=b;yield num(s,"Mensuration","A rectangular garden is "+len+" m long and "+width+" m wide. Find its perimeter.",2*(len+width)," m","Rectangle perimeter = 2(l+b); l length and b breadth.","2("+len+" + "+width+") = "+2*(len+width)+" m.");}
            case 9->{int root=a,coef=b,rhs=coef*root+c;yield num(s,"Algebra","Solve "+coef+"x + "+c+" = "+rhs+".",root,"","Isolate x by subtracting the constant and dividing by the coefficient.","x = ("+rhs+"−"+c+")/"+coef+" = "+root+".");}
            case 10->{int base=5*a,high=2*b;yield num(s,"Mensuration","Find the area of a triangle with base "+base+" cm and height "+high+" cm.",base*high/2," cm²","Area = ½ × base × perpendicular height.","½ × "+base+" × "+high+" = "+base*high/2+" cm².");}
            case 11->{int salary=100*a,after=salary*(100+p)/100;yield num(s,"Percentage change","A monthly allowance of ₹"+salary+" increases by "+p+"%. What is the new allowance?",after,"","New amount = original × (100 + increase %)/100.",""+salary+" × "+(100+p)+"/100 = ₹"+after+".");}
            case 12->{int x=100*a,discount=x*p/100;yield num(s,"Discount","A marked price is ₹"+x+". A discount of "+p+"% is offered. Find the selling price.",x-discount,"","SP = marked price × (100−discount %)/100.",""+x+"−"+discount+" = ₹"+(x-discount)+".");}
            case 13->{int k=2*a;yield num(s,"HCF and LCM","Find the least common multiple of "+3*k+" and "+5*k+".",15*k,"","Factor out the common factor, then find the LCM of the coprime factors.","LCM = "+k+" × 3 × 5 = "+15*k+".");}
            default->{int numerator=a*b;yield num(s,"Fractions","A tank contains "+numerator+" litres. Exactly 1/"+b+" is drained. How many litres remain?",numerator-a," L","Remaining = total − (total × fraction drained).",""+numerator+"−"+numerator+"/"+b+" = "+(numerator-a)+" L.");}
        };
    }
    Question reasoning(int model,int level){
        String s="Reasoning";int a=n(4,20+level*8),b=n(3,15+level*5),c=n(2,10);boolean right=r.nextBoolean();
        return switch(model%12){
            case 0->num(s,"Direction sense","A person walks "+a+" m north, then "+b+" m east, then "+a+" m south. How far is the person from the start?",b," m","Cancel opposite movements.","North and south cancel; the remaining displacement is "+b+" m east.");
            case 1->num(s,"Ranking","A candidate has rank "+a+" from the left and rank "+b+" from the right in a row. How many people are in the row?",a+b-1,"","Total = left rank + right rank − 1.",""+a+" + "+b+" − 1 = "+(a+b-1)+".");
            case 2->num(s,"Venn diagram","In a group of "+(a+b+c)+" people, "+(a+c)+" like tea and "+(b+c)+" like coffee. Everyone likes at least one. How many like both?",c,"","Both = tea + coffee − total.",""+(a+c)+" + "+(b+c)+" − "+(a+b+c)+" = "+c+".");
            case 3->num(s,"Calendar","If today is Monday, after "+(7*a+b)+" days, how many days after Monday in the weekly cycle will it be? (Monday = 0)",b%7,"","A week repeats every 7 days; use remainder.",""+(7*a+b)+" mod 7 = "+b%7+", counting Monday as zero.");
            case 4->{String d=right?"right":"left";yield choice(s,"Direction sense","Facing north, a person turns "+d+", then turns "+d+" again. Which direction is the person facing?", "South",List.of("North","East","West"),"Each right or left turn is 90°.","Two turns in the same direction make 180°, so south.");}
            case 5->num(s,"Ordering","In a queue of "+(a+b+c)+" students, "+a+" are ahead of Ravi. What is Ravi's rank from the front?",a+1,"","Rank equals number of people ahead plus one.",""+a+" + 1 = "+(a+1)+".");
            case 6->num(s,"Logical arrangement","There are "+a+" rows with "+b+" seats each. If exactly "+c+" seats are empty, how many people are seated?",a*b-c,"","Multiply rows by seats, then subtract empty seats.",""+a+" × "+b+" − "+c+" = "+(a*b-c)+".");
            case 7->num(s,"Data interpretation","A survey records "+a+" red, "+b+" blue and "+c+" green choices. How many choices were not red?",b+c,"","Add the categories other than red.",""+b+" + "+c+" = "+(b+c)+".");
            case 8->num(s,"Clock","A clock runs "+a+" minutes fast. Its displayed elapsed time is "+(a+b)+" minutes. What is the corrected elapsed time?",b,"","Subtract the clock's error from its displayed time.",""+(a+b)+" − "+a+" = "+b+" minutes.");
            case 9->num(s,"Seating arrangement","In a line, "+a+" people are seated to the left of Meena and "+b+" to her right. How many people are seated including Meena?",a+b+1,"","Add left and right and include the named person.",""+a+" + "+b+" + 1 = "+(a+b+1)+".");
            case 10->num(s,"Logical reasoning","From "+(a+b)+" boxes, "+a+" are labelled A and the remaining boxes are labelled B. Each B box contains "+c+" balls. How many balls are in B boxes?",b*c,"","Find the B boxes by subtraction, then multiply.","("+a+" + "+b+" − "+a+") × "+c+" = "+(b*c)+".");
            default->num(s,"Order and comparison","A race has "+(a+b+c)+" runners. Kiran finishes at rank "+a+", and Sunil finishes "+b+" places after Kiran. What is Sunil's rank?",a+b,"","Add the number of positions to the earlier rank.",""+a+" + "+b+" = "+(a+b)+".");
        };
    }
    private record Group(String topic,String forward,String reverse,String data){}
    static final List<Group> GROUPS=List.of(
        new Group("Geography","What is the capital of %s?","%s is the capital of which Indian state?","Telangana=Hyderabad;Karnataka=Bengaluru;Tamil Nadu=Chennai;Kerala=Thiruvananthapuram;Goa=Panaji;Maharashtra=Mumbai;Gujarat=Gandhinagar;Rajasthan=Jaipur;Odisha=Bhubaneswar;Bihar=Patna;Jharkhand=Ranchi;West Bengal=Kolkata;Assam=Dispur;Sikkim=Gangtok;Tripura=Agartala;Manipur=Imphal;Mizoram=Aizawl;Nagaland=Kohima;Meghalaya=Shillong;Arunachal Pradesh=Itanagar;Chhattisgarh=Raipur;Madhya Pradesh=Bhopal;Uttar Pradesh=Lucknow"),
        new Group("Chemistry","What is the chemical symbol of %s?","Which element has the chemical symbol %s?","Hydrogen=H;Helium=He;Lithium=Li;Carbon=C;Nitrogen=N;Oxygen=O;Fluorine=F;Neon=Ne;Sodium=Na;Magnesium=Mg;Aluminium=Al;Silicon=Si;Phosphorus=P;Sulfur=S;Chlorine=Cl;Potassium=K;Calcium=Ca;Iron=Fe;Copper=Cu;Zinc=Zn;Silver=Ag;Gold=Au;Mercury=Hg;Lead=Pb;Tin=Sn"),
        new Group("Physics","Which SI unit is used to measure %s?","The SI unit %s measures which quantity?","force=newton;power=watt;pressure=pascal;energy=joule;electric resistance=ohm;electric current=ampere;frequency=hertz;electric charge=coulomb;electric potential difference=volt;magnetic flux=weber;magnetic flux density=tesla;capacitance=farad;inductance=henry;luminous intensity=candela;thermodynamic temperature=kelvin;amount of substance=mole;mass=kilogram;length=metre;time=second"),
        new Group("Indian polity","Which Article of the Indian Constitution deals with %s?","Article %s of the Indian Constitution relates to which subject?","equality before law=14;untouchability abolition=17;protection of life and personal liberty=21;right to education=21A;freedom of conscience and religion=25;constitutional remedies=32;uniform civil code=44;fundamental duties=51A;President of India=52;Vice-President of India=63;Comptroller and Auditor-General=148;Finance Commission=280;Election Commission=324;constitutional amendment procedure=368"),
        new Group("History","In which year did the following event occur: %s?","Which listed event occurred in %s?","Battle of Plassey=1757;Battle of Buxar=1764;Permanent Settlement of Bengal=1793;Foundation of Indian National Congress=1885;Partition of Bengal=1905;Jallianwala Bagh massacre=1919;Dandi March=1930;Quit India Movement=1942;Independence of India=1947;Constitution came into force=1950;First general elections began in India=1951"),
        new Group("Computer fundamentals","What is the full form of %s?","Which acronym stands for %s?","CPU=Central Processing Unit;RAM=Random Access Memory;ROM=Read Only Memory;URL=Uniform Resource Locator;HTTP=Hypertext Transfer Protocol;HTML=Hypertext Markup Language;USB=Universal Serial Bus;LAN=Local Area Network;WAN=Wide Area Network;DNS=Domain Name System;PDF=Portable Document Format;SQL=Structured Query Language;GUI=Graphical User Interface;IP=Internet Protocol;SMTP=Simple Mail Transfer Protocol;FTP=File Transfer Protocol"),
        new Group("Biology and nutrition","Which condition is typically associated with deficiency of %s?","Deficiency of which nutrient is classically associated with %s?","vitamin A=night blindness;vitamin C=scurvy;vitamin D=rickets in children;vitamin B1=beriberi;iodine=goitre;iron=iron-deficiency anaemia"),
        new Group("Geography","On which continent is %s located?","Which listed location is on %s?","Sahara Desert=Africa;Amazon Rainforest=South America;Great Victoria Desert=Australia;Gobi Desert=Asia;Alps=Europe;Rocky Mountains=North America"),
        new Group("Books and authors","Who wrote %s?","Which of these works was written by %s?","Discovery of India=Jawaharlal Nehru;Gitanjali=Rabindranath Tagore;Godan=Munshi Premchand;Anandamath=Bankim Chandra Chattopadhyay;Malgudi Days=R. K. Narayan;Train to Pakistan=Khushwant Singh;The Guide=R. K. Narayan;Midnight's Children=Salman Rushdie;The White Tiger=Aravind Adiga;The God of Small Things=Arundhati Roy;A Suitable Boy=Vikram Seth;India Wins Freedom=Abul Kalam Azad;Arthashastra=Kautilya;Akbarnama=Abul Fazl")
    );
    List<Question> awareness(){
        List<Question> out=new ArrayList<>();
        for(Group g:GROUPS){var rows=Arrays.stream(g.data().split(";")).map(x->x.split("=",2)).toList();
            for(String[] row:rows)for(boolean reverse:new boolean[]{false,true}){
                int target=reverse?0:1,query=1-target;
                // Avoid ambiguous reverse questions where two supplied facts share the same answer.
                if(reverse&&rows.stream().filter(x->x[query].equals(row[query])).count()!=1)continue;
                var wrong=new ArrayList<String>();for(String[] x:rows)if(!x[target].equals(row[target])&&!wrong.contains(x[target]))wrong.add(x[target]);
                Collections.shuffle(wrong,r);
                out.add(choice("General Awareness",g.topic(),String.format(reverse?g.reverse():g.forward(),row[query]),row[target],wrong,"Recall the relevant standard fact and rule out the other choices.",row[0]+" — "+row[1]+"."));
            }
        }
        Collections.shuffle(out,r);return out;
    }
}
