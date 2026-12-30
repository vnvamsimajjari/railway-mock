/* Per-attempt face continuity only. No identifying database, recording or storage. */
(function(root,factory){const api=factory();if(typeof module==='object'&&module.exports)module.exports=api;else root.MockFaceContinuity=api;})(typeof globalThis==='object'?globalThis:this,function(){
  const MATCH=0.60, MISMATCH=0.68;
  const valid=d=>d&&d.length===128&&Array.from(d).every(Number.isFinite);
  function distance(a,b){if(!valid(a)||!valid(b))return Infinity;let sum=0;for(let i=0;i<128;i++)sum+=(a[i]-b[i])**2;return Math.sqrt(sum);}
  function consistent(samples){return Array.isArray(samples)&&samples.length===3&&samples.every(valid)&&samples.every((x,i)=>samples.slice(i+1).every(y=>distance(x,y)<=MATCH));}
  function classify(reference,detections){
    if(!Array.isArray(detections)||!consistent(reference))return 'unavailable';
    if(detections.length===0)return 'absent';
    if(detections.length>1)return 'multiple';
    const face=detections[0];if(!valid(face.descriptor)||!face.detection||face.detection.score<0.5||face.detection.box.width<60||face.detection.box.height<60)return 'unclear';
    const scores=reference.map(x=>distance(x,face.descriptor)).sort((a,b)=>a-b), median=scores[1];
    if(median<=MATCH)return 'match';
    if(scores[0]>=MISMATCH&&median>=MISMATCH)return 'mismatch';
    return 'unclear';
  }
  function countdown(){
    let invalidSince=null;
    return {observe(state,now){if(state==='match'||state==='break'){invalidSince=null;return {remaining:60,expired:false};}
      if(invalidSince===null)invalidSince=now;
      const remaining=Math.max(0,60-Math.floor((now-invalidSince)/1000));return {remaining,expired:remaining===0};
    }};
  }
  return Object.freeze({distance,consistent,classify,countdown});
});
