// 生成前端静态图片资源（商品图、详情图、Banner、Logo、头像），避免依赖外网图片。
// 运行：node scripts/generate-images.mjs
import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = join(dirname(fileURLToPath(import.meta.url)), '..', 'public', 'images')

const products = [
  { emoji: '👗', short: '法式碎花连衣裙', cat: 1 },
  { emoji: '👗', short: '新中式旗袍', cat: 1 },
  { emoji: '👕', short: '纯棉宽松T恤', cat: 1 },
  { emoji: '👖', short: '高腰直筒牛仔裤', cat: 1 },
  { emoji: '🧥', short: '小香风外套', cat: 1 },
  { emoji: '👔', short: '商务免烫衬衫', cat: 2 },
  { emoji: '👕', short: '重磅纯棉T恤', cat: 2 },
  { emoji: '👖', short: '冰丝速干休闲裤', cat: 2 },
  { emoji: '🧥', short: '复古工装夹克', cat: 2 },
  { emoji: '📱', short: '星芒 X50 Pro', cat: 3 },
  { emoji: '📱', short: '青柠 Note 14', cat: 3 },
  { emoji: '💻', short: 'Air 14 轻薄本', cat: 3 },
  { emoji: '🎧', short: '主动降噪耳机', cat: 3 },
  { emoji: '⌚', short: '运动智能手表', cat: 3 },
  { emoji: '❄️', short: '1.5匹变频空调', cat: 4 },
  { emoji: '🧊', short: '对开门冰箱', cat: 4 },
  { emoji: '🧺', short: '洗烘一体洗衣机', cat: 4 },
  { emoji: '🍚', short: 'IH 智能电饭煲', cat: 4 },
  { emoji: '💧', short: '玻尿酸补水面膜', cat: 5 },
  { emoji: '💄', short: '丝绒哑光口红', cat: 5 },
  { emoji: '🌹', short: '雪松木质淡香水', cat: 5 },
  { emoji: '🥜', short: '每日坚果', cat: 6 },
  { emoji: '☕', short: '冷萃即饮咖啡', cat: 6 },
  { emoji: '🍚', short: '五常大米', cat: 6 },
  { emoji: '🛏️', short: '长绒棉四件套', cat: 7 },
  { emoji: '🍳', short: '麦饭石不粘炒锅', cat: 7 },
  { emoji: '👟', short: '轻弹缓震跑鞋', cat: 8 },
  { emoji: '🏃', short: '速干运动套装', cat: 8 },
  { emoji: '🍼', short: '婴幼儿配方奶粉', cat: 9 },
  { emoji: '🧱', short: '儿童益智积木', cat: 9 }
]

const palettes = {
  1: [['#ff9a9e', '#fad0c4'], ['#fbc2eb', '#a6c1ee'], ['#ff758c', '#ff7eb3'], ['#f78ca0', '#f9748f']],
  2: [['#4b6cb7', '#182848'], ['#667eea', '#764ba2'], ['#3a6073', '#16222a'], ['#5b86e5', '#36d1dc']],
  3: [['#1e3c72', '#2a5298'], ['#0f2027', '#2c5364'], ['#2b5876', '#4e4376'], ['#141e30', '#243b55']],
  4: [['#43cea2', '#185a9d'], ['#3a7bd5', '#00d2ff'], ['#2c3e50', '#4ca1af'], ['#159957', '#155799']],
  5: [['#c471ed', '#f64f59'], ['#f857a6', '#ff5858'], ['#ee9ca7', '#ffdde1'], ['#d66d75', '#e29587']],
  6: [['#f7971e', '#ffd200'], ['#f12711', '#f5af19'], ['#ee0979', '#ff6a00'], ['#f09819', '#edde5d']],
  7: [['#d4a373', '#faedcd'], ['#a18cd1', '#fbc2eb'], ['#c79081', '#dfa579'], ['#8e9eab', '#eef2f3']],
  8: [['#11998e', '#38ef7d'], ['#02aab0', '#00cdac'], ['#134e5e', '#71b280'], ['#56ab2f', '#a8e063']],
  9: [['#89f7fe', '#66a6ff'], ['#a1c4fd', '#c2e9fb'], ['#ffdde1', '#ee9ca7'], ['#f6d365', '#fda085']]
}

const variants = ['主图', '展示图', '细节图', '场景图']
const emojiFont = 'Segoe UI Emoji, Apple Color Emoji, Noto Color Emoji'
const cnFont = 'Microsoft YaHei, PingFang SC, Hiragino Sans GB, sans-serif'

function write(rel, content) {
  const full = join(root, rel)
  mkdirSync(dirname(full), { recursive: true })
  writeFileSync(full, content, 'utf8')
}

function productSvg(p, index) {
  const [c1, c2] = palettes[p.cat][(index - 1) % 4]
  const angle = [['0%', '0%', '100%', '100%'], ['100%', '0%', '0%', '100%'], ['0%', '100%', '100%', '0%'], ['50%', '0%', '50%', '100%']][(index - 1) % 4]
  const cx = 640 + (index % 3) * 20
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 800 800">
  <defs>
    <linearGradient id="g" x1="${angle[0]}" y1="${angle[1]}" x2="${angle[2]}" y2="${angle[3]}">
      <stop offset="0" stop-color="${c1}"/><stop offset="1" stop-color="${c2}"/>
    </linearGradient>
  </defs>
  <rect width="800" height="800" fill="url(#g)"/>
  <circle cx="${cx}" cy="130" r="190" fill="#ffffff" opacity="0.12"/>
  <circle cx="${110 + (index % 4) * 30}" cy="690" r="230" fill="#ffffff" opacity="0.10"/>
  <rect x="56" y="56" width="688" height="688" rx="44" fill="#ffffff" opacity="0.14"/>
  <rect x="84" y="84" width="${variants[(index - 1) % 4].length * 34 + 44}" height="52" rx="26" fill="#ffffff" opacity="0.28"/>
  <text x="106" y="118" font-size="26" font-weight="700" fill="#ffffff" font-family="${cnFont}">${variants[(index - 1) % 4]}</text>
  <text x="400" y="420" font-size="260" text-anchor="middle" dominant-baseline="middle" font-family="${emojiFont}">${p.emoji}</text>
  <text x="400" y="628" font-size="42" font-weight="700" text-anchor="middle" fill="#ffffff" font-family="${cnFont}">${p.short}</text>
  <text x="400" y="686" font-size="22" letter-spacing="3" text-anchor="middle" fill="#ffffff" opacity="0.85" font-family="Arial, sans-serif">QINGNING MALL</text>
</svg>`
}

function detailSvg(p, index) {
  const [c1, c2] = palettes[p.cat][(index - 1) % 4]
  const lines = index === 1
    ? ['精选优质材料，做工细致', '官方正品保障，48 小时内发货']
    : ['7 天无理由退换 · 极速退款', '全国大部分地区包邮 · 运费险']
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1000 600">
  <defs>
    <linearGradient id="g" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0" stop-color="${c1}"/><stop offset="1" stop-color="${c2}"/>
    </linearGradient>
  </defs>
  <rect width="1000" height="600" fill="url(#g)"/>
  <circle cx="860" cy="110" r="180" fill="#ffffff" opacity="0.12"/>
  <circle cx="120" cy="520" r="220" fill="#ffffff" opacity="0.10"/>
  <text x="150" y="330" font-size="180" text-anchor="middle" dominant-baseline="middle" font-family="${emojiFont}">${p.emoji}</text>
  <text x="330" y="210" font-size="54" font-weight="700" fill="#ffffff" font-family="${cnFont}">${p.short}</text>
  <rect x="330" y="248" width="120" height="6" rx="3" fill="#ffffff" opacity="0.8"/>
  <text x="330" y="318" font-size="30" fill="#ffffff" opacity="0.95" font-family="${cnFont}">${lines[0]}</text>
  <text x="330" y="372" font-size="30" fill="#ffffff" opacity="0.95" font-family="${cnFont}">${lines[1]}</text>
  <text x="330" y="470" font-size="22" letter-spacing="4" fill="#ffffff" opacity="0.75" font-family="Arial, sans-serif">QINGNING MALL · 品质保障</text>
</svg>`
}

products.forEach((p, idx) => {
  const id = idx + 1
  for (let v = 1; v <= 4; v++) write(`products/p${id}-${v}.svg`, productSvg(p, v))
  for (let d = 1; d <= 2; d++) write(`products/p${id}-d${d}.svg`, detailSvg(p, d))
})

const banners = [
  { file: 'banner1.svg', c1: '#1e3c72', c2: '#2a5298', title: '3C 数码狂欢节', subtitle: '旗舰新机 至高立省 1000 元', emoji: '📱', deco: '💻 🎧 ⌚' },
  { file: 'banner2.svg', c1: '#f857a6', c2: '#ff5858', title: '夏季焕新季', subtitle: '连衣裙低至 5 折 满 300 减 50', emoji: '👗', deco: '👕 👖 🧥' },
  { file: 'banner3.svg', c1: '#11998e', c2: '#38ef7d', title: '家电以旧换新', subtitle: '一级能效 至高补贴 20%', emoji: '❄️', deco: '🧊 🧺 🍚' },
  { file: 'banner4.svg', c1: '#f7971e', c2: '#ffd200', title: '宝藏美食节', subtitle: '零食饮料 满 99 包邮', emoji: '🥜', deco: '☕ 🍚 🍎' }
]
banners.forEach((b) => {
  write(`banners/${b.file}`, `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1200 420">
  <defs>
    <linearGradient id="g" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0" stop-color="${b.c1}"/><stop offset="1" stop-color="${b.c2}"/>
    </linearGradient>
  </defs>
  <rect width="1200" height="420" fill="url(#g)"/>
  <circle cx="1050" cy="90" r="170" fill="#ffffff" opacity="0.12"/>
  <circle cx="140" cy="400" r="190" fill="#ffffff" opacity="0.10"/>
  <circle cx="930" cy="330" r="60" fill="#ffffff" opacity="0.12"/>
  <!-- 纯装饰背景：标题/副标题/按钮由页面 HTML 叠加渲染，SVG 内不再绘制文字，避免双层文字重叠 -->
  <circle cx="820" cy="230" r="210" fill="#ffffff" opacity="0.14"/>
  <text x="880" y="250" font-size="190" text-anchor="middle" dominant-baseline="middle" font-family="${emojiFont}">${b.emoji}</text>
  <text x="1110" y="390" font-size="28" text-anchor="end" fill="#ffffff" opacity="0.8" font-family="${emojiFont}">${b.deco}</text>
</svg>`)
})

write('logo.svg', `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 64">
  <rect x="2" y="6" width="52" height="52" rx="14" fill="#ff5000"/>
  <text x="28" y="43" font-size="30" font-weight="700" text-anchor="middle" fill="#ffffff" font-family="${cnFont}">青</text>
  <text x="66" y="40" font-size="32" font-weight="700" fill="#ff5000" font-family="${cnFont}">青柠商城</text>
  <text x="68" y="56" font-size="11" letter-spacing="2" fill="#999999" font-family="Arial, sans-serif">QINGNING.COM</text>
</svg>`)

write('avatar.svg', `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200">
  <defs><linearGradient id="g" x1="0%" y1="0%" x2="100%" y2="100%"><stop offset="0" stop-color="#ff9a5c"/><stop offset="1" stop-color="#ff5000"/></linearGradient></defs>
  <circle cx="100" cy="100" r="100" fill="url(#g)"/>
  <circle cx="100" cy="78" r="34" fill="#ffffff" opacity="0.95"/>
  <path d="M38 176c6-36 32-54 62-54s56 18 62 54z" fill="#ffffff" opacity="0.95"/>
</svg>`)

write('favicon.svg', `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">
  <rect width="64" height="64" rx="16" fill="#ff5000"/>
  <text x="32" y="45" font-size="36" font-weight="700" text-anchor="middle" fill="#ffffff" font-family="${cnFont}">青</text>
</svg>`)

console.log('generated images: ' + (products.length * 6 + banners.length + 3))
