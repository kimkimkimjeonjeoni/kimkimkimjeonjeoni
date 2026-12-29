import { sellerApi } from '../api/client'
import { couponRule, date, dateTime, discount, num } from '../lib/format'
import { useLoad } from '../lib/hooks'
import { Loaded, Modal, Status, Table } from './ui'

export const CouponTable = ({ rows, actions }) => (
  <Table
    rows={rows}
    rowKey="couponId"
    columns={[
      ['번호', (c) => c.couponId],
      ['쿠폰', (c) => <>{c.name}<br /><span className="small muted">{discount(c)}, {couponRule(c)}</span></>],
      ['상태', (c) => <Status value={c.status} label={c.status === 'ACTIVE' ? '발급 중' : undefined} />],
      ['발급', (c) => `${num(c.issuedQuantity)} / ${num(c.totalQuantity)}`, 'num'],
      ['사용 기간', (c) => <>{date(c.validStartAt)}부터<br />{date(c.validEndAt)}까지</>, 'date'],
      ['', (c) => <div className="row">{actions(c)}</div>],
    ]}
  />
)

export function CouponDetail({ id, onClose }) {
  const coupon = useLoad(() => sellerApi.get(`/seller/coupons/${id}`), [id])
  return (
    <Modal title="쿠폰 상세" onClose={onClose}>
      <Loaded state={coupon}>
        {(c) => (
          <dl className="facts">
            <dt>이름</dt><dd>{c.name}</dd>
            <dt>할인</dt><dd>{discount(c)}</dd>
            <dt>조건</dt><dd>{couponRule(c)}</dd>
            <dt>발급</dt><dd>{num(c.issuedQuantity)} / {num(c.totalQuantity)}장</dd>
            <dt>발급 기간</dt><dd>{dateTime(c.issueStartAt)}부터 {dateTime(c.issueEndAt)}까지</dd>
            <dt>사용 기간</dt><dd>{dateTime(c.validStartAt)}부터 {dateTime(c.validEndAt)}까지</dd>
            <dt>함께 쓰기</dt><dd>{c.stackable ? '다른 쿠폰과 함께 쓸 수 있어요' : '한 장만 쓸 수 있어요'}</dd>
          </dl>
        )}
      </Loaded>
    </Modal>
  )
}
