// 여러 화면에서 함께 쓰는 입력 칸. 규칙은 백엔드 검증과 같다.
export const loginId = { name: 'loginId', label: '아이디', required: true, pattern: '[a-z0-9]{4,15}', title: '영문 소문자와 숫자 4~15자', hint: '영문 소문자와 숫자 4~15자', autoComplete: 'username' }
export const newPassword = (name = 'password', label = '비밀번호') => ({ name, label, type: 'password', required: true, minLength: 8, maxLength: 64, hint: '영문과 숫자를 포함해 8자 이상', autoComplete: 'new-password' })
export const email = { name: 'email', label: '이메일', type: 'email', required: true, autoComplete: 'email' }
export const phone = (name = 'phone', label = '전화번호') => ({ name, label, type: 'tel', required: true, pattern: '010-[0-9]{4}-[0-9]{4}', title: '010-1234-5678 형식', placeholder: '010-1234-5678' })

export const couponFields = [
  { name: 'name', label: '쿠폰 이름', required: true, maxLength: 50 },
  { name: 'discountType', label: '할인 방식', type: 'select', required: true, options: [['AMOUNT', '금액 할인'], ['RATE', '비율 할인']] },
  { name: 'discountValue', label: '할인 금액 또는 비율(%)', type: 'number', required: true, min: 1 },
  { name: 'maxDiscountAmount', label: '최대 할인 금액', type: 'number', min: 1 },
  { name: 'minOrderAmount', label: '최소 주문 금액', type: 'number', min: 0 },
  { name: 'totalQuantity', label: '발급 수량', type: 'number', required: true, min: 1 },
  { name: 'issueStartAt', label: '발급 시작', type: 'datetime-local', required: true },
  { name: 'issueEndAt', label: '발급 종료', type: 'datetime-local', required: true },
  { name: 'validStartAt', label: '사용 시작', type: 'datetime-local', required: true },
  { name: 'validEndAt', label: '사용 종료', type: 'datetime-local', required: true },
  { name: 'stackable', label: '다른 쿠폰과 함께 쓸 수 있어요', type: 'checkbox' },
]
