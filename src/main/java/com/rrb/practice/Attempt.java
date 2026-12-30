package com.rrb.practice;
import java.io.Serializable;
import java.time.Instant;
import java.util.*;
public final class Attempt implements Serializable {
    private final Integer[] answers;
    private final BitSet visited=new BitSet(), marked=new BitSet(), hints=new BitSet();
    private final long deadline;
    private boolean submitted,breakActive;
    private final ArrayDeque<Long> approvedBreaks=new ArrayDeque<>();
    private int current;
    public Attempt(int count,long now){answers=new Integer[count];deadline=now+90*60*1000L;visited.set(0);}
    public int count(){return answers.length;}
    public int current(){return current;}
    public void go(int index){if(index<0||index>=count())return;current=index;visited.set(index);}
    public Integer answer(int index){return answers[index];}
    public void choose(int index,Integer option){if(!submitted && !breakActive && (option==null||option>=0&&option<4)) answers[index]=option;}
    public boolean visited(int index){return visited.get(index);}
    public boolean marked(int index){return marked.get(index);}
    public boolean hintSeen(int index){return hints.get(index);}
    public void mark(int index){if(!submitted&&!breakActive)marked.flip(index);}
    public void hint(int index){if(!submitted&&!breakActive)hints.set(index);}
    public int hintsUsed(){return hints.cardinality();}
    public int answered(){return (int)Arrays.stream(answers).filter(Objects::nonNull).count();}
    public int markedCount(){return marked.cardinality();}
    public long remaining(long now){return Math.max(0,(deadline-now+999)/1000);}
    public boolean breakActive(){return breakActive;}
    public int breaksRemaining(long now){while(!approvedBreaks.isEmpty()&&now-approvedBreaks.peekFirst()>=3600000L)approvedBreaks.removeFirst();return Math.max(0,2-approvedBreaks.size());}
    public boolean requestBreak(long now){if(submitted||breakActive||remaining(now)==0||breaksRemaining(now)==0)return false;breakActive=true;approvedBreaks.addLast(now);return true;}
    public void resume(){breakActive=false;}
    public boolean submitted(){return submitted;}
    public void submit(){submitted=true;}
    public record Result(int correct,int wrong,int skipped,double score) implements Serializable {
        public double accuracy(){return correct+wrong==0?0:100.0*correct/(correct+wrong);}
    }
    public Result result(List<Question> qs,String section){
        int right=0,wrong=0,skipped=0;
        for(int i=0;i<qs.size();i++){
            Question q=qs.get(i);
            if(section!=null&&!section.equals(q.section())) continue;
            Integer a=answers[i];
            if(a==null) skipped++;else if(a==q.answer()) right++;else wrong++;
        }
        return new Result(right,wrong,skipped,right-wrong/3.0);
    }
}
