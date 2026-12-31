import { Link } from 'react-router-dom'
import { dateTime, INQUIRY } from '../lib/format'
import { Status } from './ui'

// 문의 목록 한 줄. to가 있으면 링크, onClick이 있으면 버튼, 둘 다 없으면 클릭 없는 줄(action 버튼용)
// showUnread가 false면 안 읽음 점을 숨긴다 (관리자 대기 탭). 문의 번호는 관리자 화면에서만 보여 준다
export default function InquiryRow({ c, to, onClick, action, showUnread = true, showId = false }) {
  const unread = showUnread && c.hasUnread
  const body = (
    <>
      <span className={`dot ${unread ? 'on' : ''}`} aria-label={unread ? '안 읽은 메시지 있음' : undefined} />
      <span className="inquiry-main">
        <span className="row">
          <strong>{INQUIRY[c.inquiryType]} 문의</strong>
          <Status value={c.status} />
          {showId && <span className="muted">#{c.id}</span>}
        </span>
        <span className="muted inquiry-preview">{c.lastMessage?.content || '메시지가 없어요.'}</span>
      </span>
      <time className="muted">{dateTime(c.lastMessage?.createdAt || c.createdAt)}</time>
      {action}
    </>
  )
  if (to) return <Link to={to} className="inquiry-row">{body}</Link>
  if (onClick) return <button type="button" className="inquiry-row" onClick={onClick}>{body}</button>
  return <div className="inquiry-row">{body}</div>
}
