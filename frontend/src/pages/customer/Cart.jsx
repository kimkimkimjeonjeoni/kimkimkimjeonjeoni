import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { Btn, Confirm, Empty, Loaded, Photo, Status, TimeSaleBadge, useAction } from '../../components/ui'
import { won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'
import { Quantity } from './ProductDetail'

const canOrder = (i) => i.onSale && !i.soldOut && i.available

export default function Cart() {
  const navigate = useNavigate()
  const cart = useLoad(() => customerApi.get('/customer/cart'), [])
  const [off, setOff] = useState([]) // 선택을 해제한 상품
  const [clearing, setClearing] = useState(false)
  const [run, busy] = useAction()

  const change = async (fn, done) => (await run(fn, done)) && cart.reload()

  return (
    <div className="stack">
      <h1>장바구니</h1>
      <Loaded state={cart}>
        {({ items }) => {
          if (items.length === 0) return <Empty action={<Link className="btn" to="/products">상품 둘러보기</Link>}>장바구니가 비어 있어요.</Empty>
          const picked = items.filter((i) => canOrder(i) && !off.includes(i.cartItemId))
          return (
            <div className="two">
              <div>
                {items.map((i) => (
                  <div key={i.cartItemId} className="line">
                    <label className="check">
                      <input
                        type="checkbox"
                        aria-label={`${i.productName} 선택`}
                        disabled={!canOrder(i)}
                        checked={picked.includes(i)}
                        onChange={(e) => setOff(e.target.checked ? off.filter((x) => x !== i.cartItemId) : [...off, i.cartItemId])}
                      />
                    </label>
                    <Photo src={i.thumbnailUrl} name={i.productName} thumb />
                    <div className="grow">
                      <Link to={`/products/${i.productId}`}>{i.productName}</Link>
                      <div className="price-row">
                        {i.timeSale ? (
                          <>
                            <s className="was">{won(i.regularPrice * i.quantity)}</s>
                            <span className="tag left">{won(i.price * i.quantity)}</span>
                            <TimeSaleBadge regular={i.regularPrice} sale={i.price} />
                          </>
                        ) : (
                          <span className="price">{won(i.price * i.quantity)}</span>
                        )}
                      </div>
                      {!canOrder(i) && <Status value="REJECTED" label={!i.onSale ? '판매가 끝났어요' : i.soldOut ? '품절' : '재고가 부족해요'} />}
                    </div>
                    <Quantity value={i.quantity} disabled={busy} onChange={(quantity) => change(() => customerApi.patch(`/customer/cart/items/${i.cartItemId}`, { quantity }))} />
                    <Btn kind="plain mini" disabled={busy} onClick={() => change(() => customerApi.del(`/customer/cart/items/${i.cartItemId}`), '장바구니에서 뺐어요.')}>빼기</Btn>
                  </div>
                ))}
              </div>
              <aside className="panel stack">
                <dl className="sums">
                  <dt>고른 상품</dt><dd>{picked.length}개</dd>
                  <dt className="total">상품 금액</dt><dd className="total">{won(picked.reduce((sum, i) => sum + i.price * i.quantity, 0))}</dd>
                </dl>
                <p className="small muted">쿠폰과 배송비는 주문서에서 계산해요.</p>
                <Btn className="wide" disabled={busy || picked.length === 0} onClick={() => navigate(`/checkout?items=${picked.map((i) => i.cartItemId).join(',')}`)}>주문하기</Btn>
                <button type="button" className="link small" onClick={() => setClearing(true)}>장바구니 비우기</button>
              </aside>
            </div>
          )
        }}
      </Loaded>
      {clearing && (
        <Confirm title="장바구니 비우기" action="모두 빼기" danger onClose={() => setClearing(false)} onConfirm={async () => { await customerApi.del('/customer/cart'); cart.reload() }}>
          담아 둔 상품을 모두 뺄까요?
        </Confirm>
      )}
    </div>
  )
}
