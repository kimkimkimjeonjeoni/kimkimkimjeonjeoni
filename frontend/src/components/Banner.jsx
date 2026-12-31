import { useRef } from 'react'
import { Link } from 'react-router-dom'

// shortcut: 사진 대신 도형을 쓴다. 쓸 수 있는 사진이 생기면 <svg>를 <img>로 바꾼다
const SHAPES = {
  coat: 'M70 40l30-15h40l30 15 30 90-28 10-12-40v140H80V100l-12 40-28-10z',
  knit: 'M80 60l25-15q15 18 30 0l25 15 40 110-26 9-22-60v105H88V119l-22 60-26-9z',
  boot: 'M45 60h60v120l25 20v30H45zM135 80h60v110l30 20v25h-90z',
}

const SLIDES = [
  ['/products', '#9fb4c4', 'coat', '#3f4a2c', '올겨울 아우터\n한 번에 담기', '겨울 기획전'],
  ['/products', '#5e1620', 'knit', '#e8c9a0', '따뜻한 니트\n둘러보기', '니트 셀렉션'],
  ['/coupons', '#b9b6b0', 'boot', '#4a2f26', '방한 아이템\n쿠폰 받고 담기', '받을 수 있는 쿠폰 보기'],
  ['/products', '#d9cdb8', 'knit', '#6d5a8c', '새로 들어온\n니트와 셔츠', '신상품'],
  ['/brands', '#1f3a33', 'coat', '#c9a15a', '좋아하는 브랜드를\n한곳에서', '브랜드 보기'],
  ['/coupons', '#8d9aa5', 'boot', '#222222', '브랜드 쿠폰에\n플랫폼 쿠폰까지', '쿠폰 받기'],
]

export function Banner() {
  const track = useRef(null)
  const move = (direction) => {
    const el = track.current
    const max = el.scrollWidth - el.clientWidth
    const now = el.scrollLeft
    const next = Math.min(Math.max(now + direction * el.clientWidth, 0), max)
    // 이미 끝에 있을 때만 반대편으로 돈다
    el.scrollLeft = direction > 0 && now >= max - 5 ? 0 : direction < 0 && now <= 5 ? max : next
  }

  return (
    <section className="banner" aria-label="기획전">
      <div className="banner-track" ref={track}>
        {SLIDES.map(([to, background, shape, color, title, sub]) => (
          <Link key={title} to={to} className="slide" style={{ background }}>
            <svg viewBox="0 0 240 260" fill={color} aria-hidden="true"><path d={SHAPES[shape]} /></svg>
            <span className="slide-text">
              <strong>{title}</strong>
              <small>{sub}</small>
            </span>
          </Link>
        ))}
      </div>
      <button type="button" className="arrow" style={{ left: 16 }} aria-label="이전" onClick={() => move(-1)}>‹</button>
      <button type="button" className="arrow" style={{ right: 16 }} aria-label="다음" onClick={() => move(1)}>›</button>
    </section>
  )
}
