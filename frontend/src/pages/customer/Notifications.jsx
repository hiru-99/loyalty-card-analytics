import { api } from '../../api.js';
import { useSession } from '../../App.jsx';
import { Card, Empty, Status, useLoad } from '../../components.jsx';
import { dateTime } from '../../format.js';

const EMAIL_LABEL = { SENT: 'Emailed', FAILED: 'Email failed', SKIPPED: 'In-app only', PENDING: 'Email pending' };

export default function Notifications() {
  const { customerId, refreshUnread } = useSession();
  const list = useLoad(() => (customerId ? api.notifications(customerId) : Promise.resolve([])), [customerId]);

  const markRead = async (n) => {
    if (n.read) return;
    await api.markRead(n.id);
    list.reload();
    refreshUnread();
  };

  const markAll = async () => {
    await api.markAllRead(customerId);
    list.reload();
    refreshUnread();
  };

  const hasUnread = list.data?.some((n) => !n.read);

  return (
    <Card
      title="Notifications"
      subtitle="Discounts on things you frequently buy"
      actions={hasUnread && <button className="btn ghost" onClick={markAll}>Mark all as read</button>}
    >
      <Status loading={list.loading} error={list.error}>
        {list.data?.length === 0 ? <Empty>You're all caught up.</Empty> : (
          <ul className="notifications">
            {list.data?.map((n) => (
              <li key={n.id} className={n.read ? '' : 'unread'} onClick={() => markRead(n)}>
                <div className="n-dot" aria-hidden />
                <div className="n-body">
                  <div className="n-title">{n.title}</div>
                  <div>{n.message}</div>
                  <div className="muted small">
                    {dateTime(n.createdAt)} · {EMAIL_LABEL[n.emailStatus] ?? n.emailStatus}
                  </div>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Status>
    </Card>
  );
}
