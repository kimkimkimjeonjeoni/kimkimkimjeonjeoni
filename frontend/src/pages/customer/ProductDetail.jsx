import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { Btn, Loaded, Pager, Photo, Price, Status, TimeSaleBadge, useAction } from '../../components/ui'
import { date, num, won } from '../../lib/format'
import { useLoad, useSession } from '../../lib/hooks'

export const Quantity = ({ value, onChange, disabled }) => (
  <span className="qty">
    <button type="button" aria-label="수량 줄이기" disabled={disabled || value <= 1} onClick={() => onChange(value - 1)}>−</button>
    <output>{value}</output>
    <button type="button" aria-label="수량 늘리기" disabled={disabled} onClick={() => onChange(value + 1)}>+</button>
  </span>
)

export const Stars = ({ value }) => <span role="img" aria-label={`5점 중 ${value}점`}>{'★'.repeat(value)}{'☆'.repeat(5 - value)}</span>

export default function ProductDetail() {
  const { id } = useParams()
  const state = useLoad(async () => {
    const product = await customerApi.get(`/customer/products/${id}`)
    const brand = await customerApi.get(`/customer/brands/${product.brandId}`).catch(() => null)
    return { product, brand }
  }, [id])
  return (
    <div className="stack-l">
      <Loaded state={state}>{(d) => <Detail key={d.product.id} {...d} />}</Loaded>
      <Reviews key={id} productId={id} />
    </div>
  )
}

function Detail({ product, brand }) {
  const session = useSession('customer')
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const [run, busy] = useAction()
  const [quantity, setQuantity] = useState(1)
  const [like, setLike] = useState({ liked: false, likeCount: product.likeCount })

  const onTimeSale = product.salePrice !== null
  const saleSoldOut = onTimeSale && product.saleRemainingQuantity <= 0
  const cannotBuy = product.soldOut || saleSoldOut

  const needLogin = () => {
    if (session) return false
    navigate('/login', { state: { from: pathname } })
    return true
  }
  const addToCart = () => customerApi.post('/customer/cart/items', { productId: product.id, quantity })

  // 내가 이미 눌렀는지는 상품 응답에 없어서, 눌러 본 뒤 서버 응답으로 맞춘다
  const toggleLike = async () => {
    const path = `/customer/products/${product.id}/likes`
    try {
      setLike(await (like.liked ? customerApi.del(path) : customerApi.post(path)))
    } catch (e) {
      if (e.status === 409 && !like.liked) {
        setLike({ ...like, liked: true })
        throw new Error('이미 좋아요한 상품이에요. 한 번 더 누르면 취소돼요.')
      }
      throw e
    }
  }

  return (
    <section className="detail">
      <Photo src={product.thumbnailUrl} name={product.name} />
      <div className="stack" style={{ justifyItems: 'start' }}>
        {brand && <Link to={`/brands/${brand.brandId}`}>{brand.name}</Link>}
        <h1>{product.name}</h1>
        {onTimeSale && <s className="was">{won(product.price)}</s>}
        <div className="row">
          <Price value={onTimeSale ? product.salePrice : product.price} big />
          {onTimeSale && <TimeSaleBadge regular={product.price} sale={product.salePrice} />}
        </div>
        {onTimeSale && !saleSoldOut && <span className="small">{num(product.saleRemainingQuantity)}개 남음</span>}
        {product.description && <p className="pre">{product.description}</p>}
        {cannotBuy ? <Status label={product.soldOut ? '품절된 상품이에요' : '타임세일 수량이 모두 팔렸어요'} /> : <Quantity value={quantity} onChange={setQuantity} />}
        <div className="row">
          <Btn disabled={busy || cannotBuy} onClick={() => needLogin() || run(addToCart, '장바구니에 담았어요.')}>장바구니 담기</Btn>
          <Btn
            kind="plain"
            disabled={busy || cannotBuy}
            onClick={async () => {
              if (needLogin()) return
              const item = await run(addToCart)
              if (item) navigate(`/checkout?items=${item.cartItemId}`)
            }}
          >
            바로 주문
          </Btn>
          <Btn kind="plain" disabled={busy} aria-pressed={like.liked} onClick={() => needLogin() || run(toggleLike)}>
            {like.liked ? '♥' : '♡'} 좋아요 {like.likeCount}
          </Btn>
        </div>
      </div>
    </section>
  )
}

function Reviews({ productId }) {
  const [page, setPage] = useState(0)
  const reviews = useLoad(() => customerApi.get(`/customer/products/${productId}/reviews`, { page }), [productId, page])
  return (
    <section className="stack">
      <h2>리뷰</h2>
      <Loaded state={reviews} empty="아직 리뷰가 없어요.">
        {(d) => (
          <>
            <ul>
              {d.content.map((r) => (
                <li key={r.id} className="line">
                  <div className="grow">
                    <p><Stars value={r.rating} /> <span className="small muted">{date(r.createdAt)}</span></p>
                    <p className="pre">{r.content}</p>
                  </div>
                </li>
              ))}
            </ul>
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
    </section>
  )
}
