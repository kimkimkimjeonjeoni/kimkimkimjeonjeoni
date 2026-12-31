// 로컬 백엔드에 화면 확인용 데이터를 넣는다. 실행: npm run seed
// 로컬 프로필은 백엔드를 켤 때마다 DB를 새로 만들어서, 그때마다 한 번씩 실행하면 된다.
const BASE = process.env.BACKEND_URL || 'http://localhost:8080'
if (!['localhost', '127.0.0.1'].includes(new URL(BASE).hostname)) {
  console.error('로컬 서버에만 실행할 수 있어요.')
  process.exit(1)
}

const PASSWORD = 'test1234!'

async function call(method, path, { token, body } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: token }) },
    body: body && JSON.stringify(body),
  })
  const json = await res.json().catch(() => null)
  if (!res.ok) throw new Error(`${method} ${path} ${res.status} ${json?.message || ''} ${JSON.stringify(json?.validationErrors || '')}`)
  return json?.data
}
const login = async (role, loginId) => (await call('POST', `/${role}/auth/login`, { body: { loginId, password: PASSWORD } })).accessToken

// 서버는 한국 시간 기준이라 시간대 표시 없이 보낸다
const at = (hours) => new Date(Date.now() + (hours + 9) * 3600e3).toISOString().slice(0, 19)

// 상품은 소분류(3단계)에만 등록할 수 있다
const CATEGORIES = {
  패션: { 옷: ['상의', '바지'], 신발: ['운동화', '구두'], 가방: ['백팩', '에코백'] },
  생활: { 주방: ['조리도구', '컵'], 문구: ['공책', '책갈피'] },
}
const SHOPS = [
  { loginId: 'seller1', ownerName: '김하나', businessNumber: '111-11-11111', brand: '느린오후', products: [
    ['상의', '두꺼운 면 반팔 티셔츠', 29000, 120], ['상의', '브이넥 울 가디건', 68000, 40],
    ['바지', '밴딩 와이드 팬츠', 45000, 80], ['에코백', '두 겹 캔버스 에코백', 18000, 200],
  ] },
  { loginId: 'seller2', ownerName: '전두리', businessNumber: '222-22-22222', brand: '걷는사람들', products: [
    ['운동화', '매일 신는 러닝화', 89000, 60], ['구두', '소가죽 더비 슈즈', 129000, 25],
    ['백팩', '노트북 수납 백팩', 74000, 0], ['운동화', '끈 없는 슬립온', 52000, 90],
  ] },
  { loginId: 'seller3', ownerName: '이세찌', businessNumber: '333-33-33333', brand: '부엌과책상', products: [
    ['조리도구', '무쇠 프라이팬 24cm', 56000, 35], ['컵', '도톰한 머그잔 2개 세트', 24000, 150],
    ['공책', '줄 없는 공책 3권', 9900, 300], ['책갈피', '황동 책갈피', 7500, 220],
  ] },
]

// 상품 사진 (Unsplash 무료 사진)
const PHOTOS = {
    '두꺼운 면 반팔 티셔츠': '1581655353564-df123a1eb820',
    '브이넥 울 가디건': '1683315565563-f72590773805',
    '밴딩 와이드 팬츠': '1687825515654-23620796760c',
    '두 겹 캔버스 에코백': '1574365569389-a10d488ca3fb',
    '매일 신는 러닝화': '1709258228137-19a8c193be39',
    '소가죽 더비 슈즈': '1603191659812-ee978eeeef76',
    '노트북 수납 백팩': '1553062407-98eeb64c6a62',
    '끈 없는 슬립온': '1513654233834-19416b6eed13',
    '무쇠 프라이팬 24cm': '1579805625996-db7b60587362',
    '도톰한 머그잔 2개 세트': '1766848482243-4379ac576b1d',
    '줄 없는 공책 3권': '1710625040193-79a7728d7677',
    '황동 책갈피': '1669650853522-fe5a4b89a119',
    '린넨 셔츠': '1713881587420-113c1c43e28a',
}
// 위아래로 긴 사진은 아래쪽에 맞춰 자른다
const BOTTOM = ['두꺼운 면 반팔 티셔츠', '밴딩 와이드 팬츠', '무쇠 프라이팬 24cm']
const photoUrl = (name) => `https://images.unsplash.com/photo-${PHOTOS[name]}?w=600&h=600&fit=crop${BOTTOM.includes(name) ? '&crop=bottom' : ''}`
const admin = await login('admin', 'super')
if ((await call('GET', '/customer/categories')).length > 0) {
  console.log('이미 카테고리가 있어서 넣지 않았어요. 백엔드를 다시 켠 뒤 실행해 주세요.')
  process.exit(0)
}

const categoryIds = {}
async function createCategories(tree, parentId) {
  const entries = Array.isArray(tree) ? tree.map((name) => [name]) : Object.entries(tree)
  for (const [sortOrder, [name, children]] of entries.entries()) {
    const { id } = await call('POST', '/admin/categories', { token: admin, body: { name, parentId, sortOrder } })
    categoryIds[name] = id
    if (children) await createCategories(children, id)
  }
}
await createCategories(CATEGORIES, null)

const productIds = []
for (const shop of SHOPS) {
  const { sellerId } = await call('POST', '/seller/auth/signup', { body: {
    loginId: shop.loginId, password: PASSWORD, email: `${shop.loginId}@example.com`, businessNumber: shop.businessNumber,
    ownerName: shop.ownerName, ownerPhone: '010-0000-0000', businessAddress: '서울시 어딘가 1',
  } })
  await call('POST', `/admin/sellers/${sellerId}/approve`, { token: admin })
  const seller = await login('seller', shop.loginId)
  await call('POST', '/seller/brands', { token: seller, body: { name: shop.brand } })
  for (const [category, name, price, stock] of shop.products) {
    const { id } = await call('POST', '/seller/products', { token: seller, body: {
      categoryId: categoryIds[category], name, price, stock, description: `${shop.brand}의 ${name}입니다.`, thumbnailUrl: photoUrl(name),
    } })
    productIds.push(id)
  }
}
for (const p of (await call('GET', '/admin/products?status=PENDING&size=100', { token: admin })).content) {
  await call('PATCH', `/admin/products/${p.id}/approve`, { token: admin, body: { contentVersion: p.contentVersion } })
}

// 심사 화면에 보일 대기 중인 상품과 셀러
const seller1 = await login('seller', 'seller1')
await call('POST', '/seller/products', { token: seller1, body: { categoryId: categoryIds.상의, name: '린넨 셔츠', price: 49000, stock: 50, description: '심사를 기다리는 상품입니다.', thumbnailUrl: photoUrl('린넨 셔츠') } })
await call('POST', '/seller/auth/signup', { body: { loginId: 'seller4', password: PASSWORD, email: 'seller4@example.com', businessNumber: '444-44-44444', ownerName: '박네찌', ownerPhone: '010-0000-0000', businessAddress: '부산시 어딘가 2' } })

const coupon = (over) => ({
  discountType: 'AMOUNT', discountValue: 5000, maxDiscountAmount: null, minOrderAmount: 30000, totalQuantity: 100,
  issueStartAt: at(-1), issueEndAt: at(24 * 7), validStartAt: at(-1), validEndAt: at(24 * 30), stackable: true, ...over,
})
const welcome = await call('POST', '/admin/coupons', { token: admin, body: coupon({ name: '첫 주문 쿠폰' }) })
const rate = await call('POST', '/admin/coupons', { token: admin, body: coupon({ name: '주말 쿠폰', discountType: 'RATE', discountValue: 10, maxDiscountAmount: 10000 }) })
await call('POST', '/admin/coupon-events', { token: admin, body: { couponId: welcome.couponId, name: '첫 주문 쿠폰', openAt: at(-0.5) } })
await call('POST', '/admin/coupon-events', { token: admin, body: { couponId: rate.couponId, name: '주말 쿠폰', openAt: at(24) } })
await call('POST', '/seller/coupons', { token: seller1, body: coupon({ name: '느린오후 단골 쿠폰', discountValue: 3000, minOrderAmount: 0 }) })
await call('POST', '/admin/time-sales', { token: admin, body: {
  name: '오늘의 타임세일', startAt: at(-1), endAt: at(48),
  products: [{ productId: productIds[1], salePrice: 49000, limitQuantity: 20 }, { productId: productIds[4], salePrice: 69000, limitQuantity: 30 }],
} })

const customer = await login('customer', 'customer')
await call('PATCH', '/customer/me/address', { token: customer, body: { address: '서울시 어딘가 3' } })
for (const id of [productIds[0], productIds[4], productIds[9]]) await call('POST', `/customer/products/${id}/likes`, { token: customer })

console.log(`넣었어요. 비밀번호는 모두 ${PASSWORD}
  고객: customer
  셀러: seller1, seller2, seller3
  관리자: super, operator, cs`)
