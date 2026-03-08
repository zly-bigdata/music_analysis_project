;(function(){
  const isLogin = !!document.getElementById('login-form')
  if(isLogin) return initLogin()
  initDashboard()

  function initLogin(){
    const form = document.getElementById('login-form')
    const msg = document.getElementById('login-msg')
    form.addEventListener('submit', async (e)=>{
      e.preventDefault()
      const username = document.getElementById('username').value
      const password = document.getElementById('password').value
      try{
        const res = await axios.post('/login',{username,password})
        localStorage.setItem('username', username)
        msg.textContent = '登录成功'
        location.href = '/dashboard'
      }catch(err){
        msg.textContent = '用户名或密码错误'
      }
    })
  }

  function initDashboard(){
    const nickname = document.getElementById('nickname')
    const username = localStorage.getItem('username') || '游客'
    nickname.textContent = username
    const nav = document.getElementById('nav-list')
    nav.addEventListener('click',(e)=>{
      const li = e.target.closest('li')
      if(!li) return
      const key = li.getAttribute('data-key')
      nav.querySelectorAll('li').forEach(n=>n.classList.remove('active'))
      li.classList.add('active')
      if(key==='logout') { logout(); return }
      loadSection(key)
    })
    nav.querySelector('li[data-key="album"]').classList.add('active')
    loadSection('album')
  }

  async function fetchData(target){
    showLoader(true)
    try{
      const res = await axios.post('/get_page_option',{target})
      return res.data
    }finally{ showLoader(false) }
  }

  function showLoader(show){
    const el = document.getElementById('loader')
    if(!el) return
    el.classList.toggle('hidden', !show)
  }

  async function logout(){
    try{ await axios.post('/logout') }catch(e){}
    localStorage.clear()
    location.href = '/'
  }

  function newCard(title, size){
    const card = document.createElement('div')
    card.className = 'card' + (size==='large'?' large':'')
    const t = document.createElement('div')
    t.className = 'title'
    t.textContent = title
    const div = document.createElement('div')
    div.className = 'chart'
    card.appendChild(t)
    card.appendChild(div)
    return {card,div}
  }

  function palette(){
    return ['#6366f1','#10b981','#f59e0b','#ef4444','#06b6d4','#84cc16','#f43f5e','#a855f7','#3b82f6','#22c55e']
  }

  async function loadSection(key){
    const content = document.getElementById('content')
    content.innerHTML = ''
    if(key==='album'){
      const c1 = newCard('专辑类型分布统计','')
      const c2 = newCard('专辑类型观看量排行','')
      content.appendChild(c1.card)
      content.appendChild(c2.card)
      const data1 = await fetchData('album_type_counts')
      const data2 = await fetchData('album_type_views_sorted')
      renderAlbumCounts(c1.div, data1)
      renderAlbumViews(c2.div, data2)
    }else if(key==='track'){
      const c1 = newCard('观看量Top10','')
      const c2 = newCard('点赞数Top10','')
      const c3 = newCard('播放量Top10','')
      content.appendChild(c1.card)
      content.appendChild(c2.card)
      content.appendChild(c3.card)
      const data = await fetchData('track_top_metrics')
      const colors = palette()
      renderHorizontalTop10(c1.div, data, 'views_billions', '十亿', colors[0])
      renderHorizontalTop10(c2.div, data, 'likes_millions', '百万', colors[2])
      renderHorizontalTop10(c3.div, data, 'stream_billions', '十亿', colors[1])
    }else if(key==='artist'){
      const c1 = newCard('综合收听Top10','')
      const c2 = newCard('观看量Top10','')
      const c3 = newCard('播放量Top10','')
      content.appendChild(c1.card)
      content.appendChild(c2.card)
      content.appendChild(c3.card)
      const data = await fetchData('artist_top_metrics')
      const colors = palette()
      renderHorizontalTop10(c1.div, data, 'total_listened_billions', '十亿', colors[3], 'artist')
      renderHorizontalTop10(c2.div, data, 'youtube_views_billions', '十亿', colors[0], 'artist')
      renderHorizontalTop10(c3.div, data, 'spotify_stream_billions', '十亿', colors[1], 'artist')
    }else if(key==='ed'){
      const c = newCard('Ed Sheeran歌曲收听榜','large')
      content.appendChild(c.card)
      const data = await fetchData('ed_sheeran_total_listened')
      renderEdSheeran(c.div, data)
    }else if(key==='dv'){
      const c1 = newCard('高可舞性歌曲观看Top10','')
      const c2 = newCard('高愉悦度歌曲播放Top10','')
      const c3 = newCard('低愉悦度歌曲播放Top10','')
      content.appendChild(c1.card)
      content.appendChild(c2.card)
      content.appendChild(c3.card)
      const d1 = await fetchData('danceability_high_views')
      const d2 = await fetchData('valence_high_stream')
      const d3 = await fetchData('valence_low_stream')
      const colors = palette()
      renderHorizontalTop10(c1.div, d1, 'views_billions', '十亿', colors[0])
      renderVerticalTop10(c2.div, d2, 'stream_billions', '十亿', ['#10b981','#3b82f6'])
      renderVerticalTop10Alt(c3.div, d3, 'stream_billions', '十亿', '#f59e0b')
    }else if(key==='rel'){
      const c1 = newCard('观看量与点赞数关系','')
      const c2 = newCard('平台流量对比','')
      const c3 = newCard('时长与观看量关系','large')
      content.appendChild(c1.card)
      content.appendChild(c2.card)
      content.appendChild(c3.card)
      const d1 = await fetchData('scatter_views_likes')
      const d2 = await fetchData('scatter_views_stream')
      const d3 = await fetchData('scatter_duration_views')
      renderScatter(c1.div, d1, 'views_billions','likes_millions','观看量(十亿)','点赞数(百万)')
      renderScatter(c2.div, d2, 'views_billions','stream_billions','观看量(十亿)','播放量(十亿)')
      renderScatterDuration(c3.div, d3)
    }else if(key==='predict'){
      const c = newCard('观看量实际及预测对比','large')
      content.appendChild(c.card)
      const data = await fetchData('predict_result')
      renderPredictCompare(c.div, data)
    }
  }

  function makeChart(el){
    const chart = echarts.init(el)
    window.addEventListener('resize',()=>chart.resize())
    return chart
  }

  function renderAlbumCounts(el, data){
    const chart = makeChart(el)
    const seriesData = data.map(d=>({name:d.album_type, value:d.cnt}))
    chart.setOption({
      textStyle:{color:'#1f2937'},
      color: palette(),
      tooltip:{trigger:'item', formatter:'{b}: {c} ({d}%)'},
      legend:{show:false},
      series:[{
        name:'专辑类型分布',
        type:'pie',
        radius:['40%','70%'], // 圈形(环形)饼图
        avoidLabelOverlap:true,
        itemStyle:{ borderRadius:8, borderColor:'#ffffff', borderWidth:2 },
        label:{ show:true, color:'#374151', formatter:'{b}\n{c}' },
        emphasis:{ scale:true, scaleSize:8 },
        data:seriesData
      }]
    })
  }

  function renderAlbumViews(el, data){
    const chart = makeChart(el)
    const sorted = [...data].sort((a,b)=>b.views_billions - a.views_billions)
    const seriesData = sorted.map(d=>({name:d.album_type, value:d.views_billions}))
    chart.setOption({
      textStyle:{color:'#1f2937'},
      color: palette(),
      tooltip:{trigger:'item', formatter:'{b}: {c} 十亿 ({d}%)'},
      legend:{show:false},
      series:[{
        name:'观看量(十亿)',
        type:'pie',
        roseType:'radius', // 南丁格尔玫瑰图
        radius:['20%','80%'],
        center:['50%','55%'],
        label:{ show:true, color:'#374151' },
        itemStyle:{ borderRadius:6 },
        data:seriesData
      }]
    })
  }

  function renderTrackMetrics(el, data){
    const chart = makeChart(el)
    const x = data.map(d=>d.track)
    const views = data.map(d=>d.views_billions)
    const likes = data.map(d=>d.likes_millions)
    const stream = data.map(d=>d.stream_billions)
    chart.setOption({
      textStyle:{color:'#1f2937'},
      color: [palette()[0],palette()[2],palette()[1]],
      tooltip:{trigger:'axis'},
      legend:{data:['观看量(十亿)','点赞数(百万)','播放量(十亿)'], textStyle:{color:'#374151'}},
      grid:{left:40,right:20,bottom:80,top:40},
      xAxis:{type:'category',data:x,axisLabel:{rotate:30,color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}}},
      yAxis:[{type:'value',axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},{type:'value',axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{show:false}}],
      series:[
        {name:'观看量(十亿)',type:'bar',data:views,barMaxWidth:28},
        {name:'点赞数(百万)',type:'bar',data:likes,barMaxWidth:28},
        {name:'播放量(十亿)',type:'bar',data:stream,barMaxWidth:28}
      ]
    })
  }

  function renderArtistMetrics(el, data){
    const chart = makeChart(el)
    const x = data.map(d=>d.artist)
    const total = data.map(d=>d.total_listened_billions)
    const views = data.map(d=>d.youtube_views_billions)
    const stream = data.map(d=>d.spotify_stream_billions)
    chart.setOption({
      textStyle:{color:'#1f2937'},
      color:[palette()[3],palette()[0],palette()[1]],
      tooltip:{trigger:'axis'},
      legend:{data:['综合收听(十亿)','观看量(十亿)','播放量(十亿)'], textStyle:{color:'#374151'}},
      grid:{left:40,right:20,bottom:80,top:40},
      xAxis:{type:'category',data:x,axisLabel:{rotate:20,color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}}},
      yAxis:{type:'value',axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      series:[
        {name:'综合收听(十亿)',type:'bar',data:total,barMaxWidth:28},
        {name:'观看量(十亿)',type:'bar',data:views,barMaxWidth:28},
        {name:'播放量(十亿)',type:'bar',data:stream,barMaxWidth:28}
      ]
    })
  }

  function renderEdSheeran(el, data){
    const chart = makeChart(el)
    const sorted = [...data].sort((a,b)=>b.total_listened_billions - a.total_listened_billions)
    const x = sorted.map(d=>d.track)
    const y = sorted.map(d=>d.total_listened_billions)
    chart.setOption({
      textStyle:{color:'#1f2937'},
      tooltip:{trigger:'axis', formatter:(p)=> p[0].name + ': ' + Number(p[0].value).toFixed(1) + ' 十亿'},
      grid:{left:40,right:40,bottom:80,top:50},
      xAxis:{type:'category',data:x,axisLabel:{rotate:25,color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}}},
      yAxis:{type:'value',axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      series:[{
        type:'bar',
        data:y.map(v=>({value:v})),
        barWidth:28,
        itemStyle:{
          borderRadius:[8,8,0,0],
          color:new echarts.graphic.LinearGradient(0,0,0,1,[
            {offset:0,color:'#6366f1'},
            {offset:1,color:'#10b981'}
          ])
        },
        emphasis:{focus:'series', itemStyle:{shadowBlur:12, shadowColor:'rgba(0,0,0,0.15)'}},
        label:{show:true, position:'top', color:'#374151', formatter:(p)=> Number(p.value).toFixed(1) + ' 十亿'}
      }]
    })
  }

  function renderBar(el, data, xKey, yKey, yLabel){
    const chart = makeChart(el)
    const x = data.map(d=>d[xKey])
    const y = data.map(d=>d[yKey])
    chart.setOption({
      textStyle:{color:'#1f2937'},
      color:[palette()[0]],
      tooltip:{trigger:'axis'},
      grid:{left:40,right:20,bottom:60,top:30},
      xAxis:{type:'category',data:x,axisLabel:{rotate:25,color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}}},
      yAxis:{type:'value',name:yLabel,axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      series:[{type:'bar',data:y,barMaxWidth:32}]
    })
  }

  function renderHorizontalTop10(el, data, key, unitLabel, color, yKey='track'){
    const chart = makeChart(el)
    const sorted = [...data].sort((a,b)=>b[key]-a[key]).slice(0,10)
    const y = sorted.map(d=>d[yKey])
    const x = sorted.map(d=>d[key])
    chart.setOption({
      textStyle:{color:'#1f2937'},
      color:[color],
      tooltip:{trigger:'item', formatter:(p)=> p.name + ': ' + p.value + ' ' + unitLabel},
      grid:{left:160,right:24,bottom:30,top:56},
      xAxis:{type:'value',axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      yAxis:{type:'category',data:y,axisLabel:{color:'#374151', formatter:(v)=> v.length>14? (v.slice(0,14)+'…') : v},axisLine:{lineStyle:{color:'#9ca3af'}}},
      series:[{type:'bar',data:x,barMaxWidth:24,label:{show:true,position:'right',formatter:val=>val.value+' '+unitLabel,color:'#374151'}}]
    })
  }

  function renderScatter(el, data, xKey, yKey, xName, yName){
    const chart = makeChart(el)
    const byType = {}
    for(const d of data){
      const t = d.album_type || '未分类'
      if(!byType[t]) byType[t] = []
      byType[t].push({value:[d[xKey], d[yKey]], name:t})
    }
    const types = Object.keys(byType)
    const colors = palette()
    const series = types.map((t,i)=>({
      name:t,
      type:'scatter',
      data:byType[t],
      symbolSize:v=>Math.max(6,Math.min(18,v[1]/10)),
      itemStyle:{color:colors[i % colors.length]}
    }))
    chart.setOption({
      textStyle:{color:'#1f2937'},
      tooltip:{trigger:'item', formatter:(p)=> `${p.name}: (${p.value[0]}, ${p.value[1]})`},
      legend:{show:true, top:8, textStyle:{color:'#374151'}},
      grid:{left:40,right:20,bottom:40,top:56},
      xAxis:{type:'value',name:xName,axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      yAxis:{type:'value',name:yName,axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      series
    })
  }

  function renderScatterDuration(el, data){
    const chart = makeChart(el)
    const xKey = 'duration_minutes'
    const yKey = 'views'
    const xName = '时长'
    const yName = '观看量'
    const byType = {}
    let maxY = 0
    for(const d of data){
      const t = d.album_type || '未分类'
      if(!byType[t]) byType[t] = []
      const yVal = d[yKey]
      maxY = Math.max(maxY, yVal || 0)
      byType[t].push({value:[d[xKey], yVal], name:t})
    }
    const types = Object.keys(byType)
    const colors = palette()
    const series = types.map((t,i)=>({
      name:t,
      type:'scatter',
      data:byType[t],
      symbolSize:v=> 6 + Math.min(10, (v[1] / (maxY || 1)) * 10),
      itemStyle:{color:colors[i % colors.length]}
    }))
    const formatViews = (val)=>{
      if(val>=1e8) return (val/1e8).toFixed(1)+'亿'
      if(val>=1e6) return (val/1e6).toFixed(1)+'M'
      if(val>=1e3) return (val/1e3).toFixed(0)+'K'
      return String(val)
    }
    chart.setOption({
      textStyle:{color:'#1f2937'},
      tooltip:{trigger:'item', formatter:(p)=> `${p.name}: (${p.value[0]} 分钟, ${formatViews(p.value[1])})`},
      legend:{show:true, top:8, textStyle:{color:'#374151'}},
      grid:{containLabel:true, left:50,right:30,bottom:50,top:90},
      xAxis:{
        type:'value',
        name:xName,
        nameLocation:'end',
        nameGap:36,
        axisLabel:{color:'#374151', formatter:(v)=> Number(v).toFixed(0), hideOverlap:true, margin:12},
        axisLine:{lineStyle:{color:'#9ca3af'}},
        splitLine:{lineStyle:{color:'#e5e7eb'}}
      },
      yAxis:{
        type:'value',
        name:yName,
        nameGap:32,
        axisLabel:{color:'#374151', formatter:(v)=> formatViews(v), hideOverlap:true, margin:10},
        axisLine:{lineStyle:{color:'#9ca3af'}},
        splitLine:{lineStyle:{color:'#e5e7eb'}}
      },
      series
    })
  }

  function renderVerticalTop10(el, data, key, unitLabel, gradientColors){
    const chart = makeChart(el)
    const sorted = [...data].sort((a,b)=>b[key]-a[key]).slice(0,10)
    const x = sorted.map(d=>d.track)
    const y = sorted.map(d=>d[key])
    chart.setOption({
      textStyle:{color:'#1f2937'},
      tooltip:{trigger:'item', formatter:(p)=> p.name + ': ' + Number(p.value).toFixed(2) + ' ' + unitLabel},
      grid:{left:50,right:40,bottom:80,top:56},
      xAxis:{type:'category',data:x,axisLabel:{rotate:25,color:'#374151',formatter:(v)=> v.length>12? (v.slice(0,12)+'…') : v},axisLine:{lineStyle:{color:'#9ca3af'}}},
      yAxis:{type:'value',axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      series:[{
        type:'bar',
        data:y,
        barWidth:26,
        itemStyle:{
          borderRadius:[8,8,0,0],
          color:new echarts.graphic.LinearGradient(0,0,0,1,[
            {offset:0,color:gradientColors[0]},
            {offset:1,color:gradientColors[1]}
          ])
        },
        emphasis:{focus:'series', itemStyle:{shadowBlur:12, shadowColor:'rgba(0,0,0,0.15)'}},
        label:{show:true, position:'top', color:'#374151', formatter:(p)=> Number(p.value).toFixed(2)+' '+unitLabel}
      }]
    })
  }

  function renderVerticalTop10Alt(el, data, key, unitLabel, color){
    const chart = makeChart(el)
    const sorted = [...data].sort((a,b)=>b[key]-a[key]).slice(0,10)
    const x = sorted.map(d=>d.track)
    const y = sorted.map(d=>d[key])
    chart.setOption({
      textStyle:{color:'#1f2937'},
      tooltip:{trigger:'item', formatter:(p)=> p.name + ': ' + Number(p.value).toFixed(2) + ' ' + unitLabel},
      grid:{left:50,right:40,bottom:80,top:56},
      xAxis:{type:'category',data:x,axisLabel:{rotate:25,color:'#374151',formatter:(v)=> v.length>12? (v.slice(0,12)+'…') : v},axisLine:{lineStyle:{color:'#9ca3af'}}},
      yAxis:{type:'value',axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      series:[{
        type:'bar',
        data:y,
        barWidth:24,
        itemStyle:{ borderRadius:[12,12,12,12], color:color },
        emphasis:{focus:'series'},
        label:{show:true, position:'insideTop', color:'#111827', formatter:(p)=> Number(p.value).toFixed(2)+' '+unitLabel}
      }]
    })
  }

  function renderPredictCompare(el, data){
    const chart = makeChart(el)
    const tracks = data.map((d,i)=> d.track ? d.track : ('样本'+(i+1)))
    const actual = data.map(d=> (d.label_views!=null? d.label_views : d.label))
    const predicted = data.map(d=> (d.prediction_views!=null? d.prediction_views : d.prediction))
    const total = data.length
    const endPercent = total>0 ? Math.round(100 * Math.min(40, total)/total) : 100
    chart.setOption({
      textStyle:{color:'#1f2937'},
      color:['#3b82f6','#ef4444'],
      tooltip:{trigger:'axis', formatter:(params)=>{
        const idx = params[0].dataIndex
        const lines = params.map(p=> `${p.seriesName}: ${p.value}`)
        return `${tracks[idx]}<br/>${lines.join('<br/>')}`
      }},
      legend:{data:['实际观看量','预测观看量'], top:8, textStyle:{color:'#374151'}},
      grid:{left:50,right:40,bottom:60,top:84},
      xAxis:{
        type:'category',
        data:tracks,
        axisLabel:{color:'#374151', formatter:(v)=> v.length>12? (v.slice(0,12)+'…') : v, hideOverlap:true, margin:12},
        axisLine:{lineStyle:{color:'#9ca3af'}}
      },
      yAxis:{type:'value',axisLabel:{color:'#374151'},axisLine:{lineStyle:{color:'#9ca3af'}},splitLine:{lineStyle:{color:'#e5e7eb'}}},
      dataZoom:[{type:'inside', xAxisIndex:0, start:0, end:endPercent, zoomOnMouseWheel:true, moveOnMouseWheel:true}],
      series:[
        {name:'实际观看量',type:'line',smooth:true,data:actual,areaStyle:{opacity:.12}},
        {name:'预测观看量',type:'line',smooth:true,data:predicted,areaStyle:{opacity:.12}}
      ]
    })
  }
})();
