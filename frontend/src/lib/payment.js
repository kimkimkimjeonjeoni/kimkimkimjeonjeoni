import * as PortOne from '@portone/browser-sdk/v2'
import { customerApi } from '../api/client'

// 결제가 끝나면 이 화면에서 서버에 결제 승인을 요청한다
export const completePath = (orderId) => `/order/complete?orderId=${orderId}`

// 주문 생성 응답으로 PortOne 결제창(KG이니시스 · 카드)을 연다
// PC는 결제창이 닫히면 결과를 돌려주고, 모바일은 결제 후 redirectUrl로 이동한다 (이때는 돌아오지 않음)
// 금액 · 결제 ID는 서버가 주문을 만들 때 정한 값만 쓴다
export async function requestPayment(order, customer) {
  const { storeId, channelKey } = await customerApi.get('/customer/payments/config')
  return PortOne.requestPayment({
    storeId,
    channelKey,
    paymentId: order.portonePaymentId,
    orderName: order.orderName,
    totalAmount: order.paymentAmount,
    currency: 'KRW',
    payMethod: 'CARD',
    customer,
    redirectUrl: `${window.location.origin}${completePath(order.orderId)}`,
  })
}
