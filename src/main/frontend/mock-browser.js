// Browser-only media, fullscreen and exam monitoring. No data is uploaded.
function bindEnrollment() {
          this.addEventListener('click', async () => {
            const root=this.closest('vaadin-vertical-layout.mock-shell'); if(!root)return;
            if(root._proctorStream && root._proctorStream.getTracks().every(t=>t.readyState==='live') && root._faceDetectorReady && window.MockFaceContinuity?.consistent(root._proctorFaceReference||[])) {root.$server.proctorReady(); return;}
            this.disabled=true;
            const tell=msg=>{const node=root.querySelector('[data-proctor-enrollment]');if(node)node.textContent=msg;};
            const loadScript=path=>new Promise((resolve,reject)=>{const script=document.createElement('script');script.src=path;script.onload=resolve;script.onerror=reject;document.head.appendChild(script);});
            let captureProblem='Camera, mic or face comparison unavailable. Allow permissions or retry in good light.';
            root._proctorFaceReference=null;
            try {
              if(!navigator.mediaDevices?.getUserMedia) throw new Error('Unavailable');
              const stream=await navigator.mediaDevices.getUserMedia({video:{facingMode:'user'},audio:true});
              if(!this.isConnected){stream.getTracks().forEach(t=>t.stop());return;}root._proctorStream=stream;
              try {
                const AudioCtx=window.AudioContext||window.webkitAudioContext;
                if(AudioCtx){const ctx=new AudioCtx(); await ctx.resume(); const analyser=ctx.createAnalyser();analyser.fftSize=256;ctx.createMediaStreamSource(stream).connect(analyser);root._proctorAudio={ctx,analyser};}
              } catch(ignore){}
              const box=root.querySelector('[data-proctor-preview]');let video=box?.querySelector('video');if(!video&&box){video=document.createElement('video');video.autoplay=true;video.muted=true;video.playsInline=true;box.appendChild(video);} if(video){video.srcObject=stream;await video.play();}
              tell('Loading private on-device face check…');
              if(!window.faceapi)await loadScript('/proctor/face-api.min.js');
              if(!window.MockFaceContinuity)await loadScript('/proctor/face-continuity.js');
              const nets=window.faceapi.nets;
              await Promise.all([nets.tinyFaceDetector,nets.faceLandmark68TinyNet,nets.faceRecognitionNet].filter(n=>!n.isLoaded).map(n=>n.loadFromUri('/proctor')));
              const reference=[];
              for(let i=0;i<3;i++){
                if(!this.isConnected||root._proctorStream!==stream){stream.getTracks().forEach(t=>t.stop());return;}
                tell('Capturing reference face '+(i+1)+' / 3. Look at the camera, one face only.');
                const faces=await window.faceapi.detectAllFaces(video,new window.faceapi.TinyFaceDetectorOptions({inputSize:160,scoreThreshold:0.45})).withFaceLandmarks(true).withFaceDescriptors();
                if(faces.length!==1||faces[0].detection.score<0.5||faces[0].detection.box.width<60||faces[0].detection.box.height<60){captureProblem='One clear face is required. Move closer, improve the lighting and retry.';throw new Error('unclear reference');}
                reference.push(new Float32Array(faces[0].descriptor));if(i<2)await new Promise(resolve=>setTimeout(resolve,250));
              }
              if(!window.MockFaceContinuity.consistent(reference)){captureProblem='The reference samples did not match. Keep one face steady and retry.';throw new Error('inconsistent reference');}
              if(!this.isConnected||root._proctorStream!==stream){stream.getTracks().forEach(t=>t.stop());return;}
              root._proctorFaceReference=reference;root._faceDetectorReady=true;root.$server.proctorReady();
            } catch(e) {if(root._proctorStream)root._proctorStream.getTracks().forEach(t=>t.stop());root._proctorStream=null;root._faceDetectorReady=false;root._proctorFaceReference=null;if(root._proctorAudio)root._proctorAudio.ctx.close().catch(()=>{});root._proctorAudio=null;if(this.isConnected)root.$server.proctorDenied(captureProblem);} finally {this.disabled=false;}
          });
}

function attachPreview() {
      const root=this, box=root.querySelector('[data-proctor-preview]'); if(!box)return;
      let v=box.querySelector('video'); if(!v){v=document.createElement('video');v.autoplay=true;v.muted=true;v.playsInline=true;box.appendChild(v);}
      v.srcObject=root._proctorStream||null; if(v.srcObject)v.play().catch(()=>{});
      if(root._proctorMeter)clearInterval(root._proctorMeter);
      root._proctorMeter=setInterval(()=>{const m=root.querySelector('[data-proctor-mic]');if(!m)return;const stream=root._proctorStream;if(!stream){m.textContent='Microphone: waiting';return;}const active=stream.getAudioTracks().some(t=>t.readyState==='live'&&t.enabled); const an=root._proctorAudio?.analyser;if(an&&active){const b=new Uint8Array(an.frequencyBinCount);an.getByteFrequencyData(b);const avg=b.reduce((sum,x)=>sum+x,0)/b.length;m.textContent=avg>7?'Microphone: active • sound detected':'Microphone: active';}else m.textContent=active?'Microphone: active':'Microphone: off';},350);
}

function startProctor() {
      const root=this; root._examActive=true;root._breakApproved=false;
      if(root._guardCleanup)root._guardCleanup();
      let hideTimer,hiddenAt=0,ended=false;
      const end=(reason)=>{if(ended||!root._examActive)return;ended=true;root.$server.proctorViolation(reason);};
      const visibility=()=>{if(!root._examActive)return;if(document.hidden){hiddenAt=Date.now();hideTimer=setTimeout(()=>{if(document.hidden)end('Exam tab or app left for more than 3 seconds.');},3000);}else{clearTimeout(hideTimer);if(hiddenAt&&Date.now()-hiddenAt>=3000)end('Exam tab or app left for more than 3 seconds.');hiddenAt=0;}};
      const stopped=()=>end('Camera or microphone access ended.');
      const tracks=root._proctorStream?.getTracks()||[];
      if(tracks.length<2||tracks.some(t=>t.readyState!=='live')){end('Camera or microphone was not active.');return;}
      tracks.forEach(t=>t.addEventListener('ended',stopped));document.addEventListener('visibilitychange',visibility);
      let detecting=false, detectionStarted=0;
      const countdown=root._faceDetectorReady&&window.MockFaceContinuity?window.MockFaceContinuity.countdown():null;
      const labels={absent:'Face not detected',mismatch:'Face mismatch',multiple:'Multiple faces detected',unclear:'Face unclear — improve lighting or position',unavailable:'Face check unavailable'};
      const display=(message,warn)=>{const node=root.querySelector('[data-proctor-face]'),alert=root.querySelector('[data-proctor-alert]');if(node){node.textContent=message;node.setAttribute('data-warning',warn?'true':'false');}if(alert){alert.textContent=warn?message:'';alert.hidden=!warn;}};
      if(!countdown){end('Face check unavailable for 60 seconds.');return;}
      const reportState=state=>{
        if(!root._examActive||ended)return;
        const result=countdown.observe(state,Date.now());
        if(state==='match'){display('Candidate face matches reference',false);return;}
        display(labels[state]+' • restore reference face in '+result.remaining+' s',true);
        if(result.expired)end((state==='multiple'?'Face check: multiple faces detected':labels[state])+' for 60 seconds.');
      };
      const faceCheck=async()=>{
        if(!root._examActive||ended)return;
        if(root._breakApproved){countdown.observe('break',Date.now());display('Break approved • face check paused',false);return;}
        if(detecting){if(Date.now()-detectionStarted>15000)reportState('unavailable');return;}detecting=true;detectionStarted=Date.now();let state='unavailable';
        try{const v=root.querySelector('[data-proctor-preview] video');if(v&&v.readyState>=2&&root._faceDetectorReady){
          const found=await window.faceapi.detectAllFaces(v,new window.faceapi.TinyFaceDetectorOptions({inputSize:160,scoreThreshold:0.45})).withFaceLandmarks(true).withFaceDescriptors();
          state=window.MockFaceContinuity.classify(root._proctorFaceReference,found);
        }}catch(e){state='unavailable';}finally{detecting=false;}
        if(!root._examActive||ended)return;
        if(root._breakApproved){countdown.observe('break',Date.now());return;}
        reportState(state);
      };
      const faceInterval=setInterval(faceCheck,2500);faceCheck();
      root._guardCleanup=()=>{clearInterval(faceInterval);clearTimeout(hideTimer);document.removeEventListener('visibilitychange',visibility);tracks.forEach(t=>t.removeEventListener('ended',stopped));};
}

function stopProctor() {
      this._examActive=false;if(this._guardCleanup)this._guardCleanup();this._guardCleanup=null;
      if(this._proctorMeter)clearInterval(this._proctorMeter);this._proctorMeter=null;
      if(this._proctorStream)this._proctorStream.getTracks().forEach(t=>t.stop());this._proctorStream=null;this._faceDetectorReady=false;this._proctorFaceReference=null;
      if(this._proctorAudio)this._proctorAudio.ctx.close().catch(()=>{});this._proctorAudio=null;
      if(document.fullscreenElement)document.exitFullscreen().catch(()=>{});
}

function bindEnterFullscreen() {
  this.addEventListener('click',()=>{if(document.fullscreenEnabled&&!document.fullscreenElement)document.documentElement.requestFullscreen().catch(()=>{});});
}

function bindToggleFullscreen() {
  this.addEventListener('click',()=>{if(document.fullscreenElement)document.exitFullscreen().catch(()=>{});else if(document.fullscreenEnabled)document.documentElement.requestFullscreen().catch(()=>{});});
}

function setBreak(approved) { this._breakApproved=approved; }

window.RailMockBrowser = {bindEnrollment, attachPreview, startProctor, stopProctor, bindEnterFullscreen, bindToggleFullscreen, setBreak};
