const slides = [
  ['home','#ffae70','مواقيت اليوم','Today’s prayer times'],
  ['log','#bddfcb','تسجيل الصلاة','Prayer log'],
  ['settings','#f7b29e','التذكيرات','Reminders'],
  ['stats','#cdbff1','المواظبة','Weekly progress'],
  ['language','#bdd6cb','اللغة والمظهر','Language and theme'],
  ['maker','#cdbff1','عن المطوّر','Developer']
]
const stage = document.querySelector('.stage')
let current = 0
function show(index) {
  current = (index + slides.length) % slides.length
  const [name,color,ar,en] = slides[current]
  stage.querySelector('img').src = (document.documentElement.lang === 'en' ? 'media/en/' : 'media/') + name + '.png'
  stage.style.backgroundColor = color
  stage.querySelector('span').textContent = document.documentElement.lang === 'ar' ? ar : en
}
stage.querySelectorAll('button').forEach((button,index) => {
  button.onclick = () => show(current + (index ? 1 : -1))
})
show(0)
const modal = document.querySelector('dialog')
const clip = modal.querySelector('video')
document.querySelector('.play').onclick = () => {
  modal.showModal()
  clip.play().catch(() => {})
}
modal.querySelector('button').onclick = () => modal.close()
modal.onclose = () => clip.pause()
