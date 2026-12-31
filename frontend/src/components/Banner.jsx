import { Link } from 'react-router-dom'

// Unsplash 무료 사진
const photo = (id, w, h) => `https://images.unsplash.com/photo-${id}?w=${w}&h=${h}&fit=crop`

const FEATURES = [
  ['/products', '1574201635302-388dd92a4c3f', '니트 셀렉션'],
  ['/products', '1768155376869-c07db06f2c47', '방한 부츠'],
  ['/brands', '1603400521630-9f2de124b33b', '브랜드 모아보기'],
]

export function Hero() {
  return (
    <section className="hero" aria-label="겨울 기획전">
      <img src={photo('1678884399113-0a2b079a31f5', 1600, 900)} alt="" />
      <div className="wrap">
        <p>WINTER COLLECTION</p>
        <h1>따뜻함을 담는 계절</h1>
        <Link to="/products">컬렉션 보기</Link>
      </div>
    </section>
  )
}

export function Features() {
  return (
    <div className="trio">
      {FEATURES.map(([to, id, title]) => (
        <Link key={title} to={to}>
          <img src={photo(id, 700, 800)} alt="" loading="lazy" />
          <h3>{title}</h3>
          <span>보러 가기</span>
        </Link>
      ))}
    </div>
  )
}
