export const won = (n) => `${Number(n ?? 0).toLocaleString('ko-KR')}원`
export const num = (n) => Number(n ?? 0).toLocaleString('ko-KR')
export const date = (s) => (s ? s.slice(0, 10).replaceAll('-', '.') : '-')
export const dateTime = (s) => (s ? `${date(s)} ${s.slice(11, 16)}` : '-')

export const discount = (c) =>
  c.discountType === 'RATE' ? `${Number(c.discountValue)}% 할인` : `${won(c.discountValue)} 할인`
export const couponRule = (c) =>
  [
    Number(c.minOrderAmount) > 0 ? `${won(c.minOrderAmount)} 이상 주문할 때` : '주문 금액 제한 없음',
    c.maxDiscountAmount && `최대 ${won(c.maxDiscountAmount)}`,
  ]
    .filter(Boolean)
    .join(', ')

// [화면에 보일 이름, 색]
const STATUS = {
  PENDING_PAYMENT: ['결제 대기', 'wait'],
  PAID: ['결제 완료', 'good'],
  COMPLETED: ['주문 완료', 'good'],
  CANCELLED: ['취소', 'bad'],
  ORDERED: ['주문 접수'],
  PREPARING: ['배송 준비'],
  DELIVERING: ['배송 중'],
  DELIVERED: ['배송 완료', 'good'],
  CONFIRMED: ['구매 확정', 'good'],
  RETURNED: ['반품', 'bad'],
  READY: ['결제 전', 'wait'],
  FAILED: ['결제 실패', 'bad'],
  PARTIALLY_CANCELLED: ['부분 취소'],
  PENDING: ['승인 대기', 'wait'],
  APPROVED: ['승인', 'good'],
  REJECTED: ['거절', 'bad'],
  SUSPENDED: ['정지', 'bad'],
  ACTIVE: ['활성', 'good'],
  INACTIVE: ['비활성', 'bad'],
  STOPPED: ['발급 중지', 'bad'],
  UNUSED: ['사용 가능', 'good'],
  USED: ['사용 완료'],
  EXPIRED: ['기간 만료', 'bad'],
  WAITING: ['상담 대기', 'wait'],
  IN_PROGRESS: ['상담 중', 'good'],
  CLOSED: ['상담 종료'],
}
export const statusOf = (s) => STATUS[s] || [s]

export const GRADE = { WELCOME: '웰컴', SILVER: '실버', GOLD: '골드' }
export const ADMIN_ROLE = { SUPER: '최고 관리자', OPERATOR: '운영 관리자', CS: '상담 관리자' }
export const INQUIRY = {
  PRODUCT: '상품',
  DELIVERY: '배송',
  EXCHANGE: '교환',
  REFUND: '환불',
  PAYMENT: '결제',
  CUSTOMER: '회원',
  EVENT: '이벤트',
  REPORT: '신고',
  ETC: '기타',
}

// 카테고리 나무를 한 줄로 편다. path는 '옷 > 상의 > 티셔츠' 같은 전체 경로
export const flatCategories = (tree = [], parent = '') =>
  tree.flatMap((c) => {
    const path = parent ? `${parent} > ${c.name}` : c.name
    return [{ ...c, path }, ...flatCategories(c.children, path)]
  })
