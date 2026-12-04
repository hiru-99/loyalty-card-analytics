import { api } from '../../api.js';
import { useSession } from '../../App.jsx';
import { Card, Empty, Status, useLoad } from '../../components.jsx';
import { date, daysFromToday } from '../../format.js';

export default function Offers() {
  const { customerId } = useSession();
  const offers = useLoad(() => (customerId ? api.offers(customerId) : Promise.resolve([])), [customerId]);

  return (
    <Card title="Offers for you" subtitle="Running promotions on the products, brands and categories you buy">
      <Status loading={offers.loading} error={offers.error}>
        {offers.data?.length === 0 ? (
          <Empty>No current promotions match your shopping habits. We'll notify you when one does.</Empty>
        ) : (
          <div className="offer-grid">
            {offers.data?.map(({ promotion: p, reason }) => {
              const left = daysFromToday(p.endDate);
              return (
                <article key={p.id} className="offer">
                  <div className="offer-discount">{p.discountLabel}</div>
                  <h3>{p.targetName}</h3>
                  <div className="muted small">{p.title} · {p.targetType.toLowerCase()}</div>
                  {p.description && <p>{p.description}</p>}
                  <p className="offer-reason">{reason}</p>
                  <div className="small">
                    Until {date(p.endDate)}{' '}
                    <span className={left <= 3 ? 'chip warn' : 'chip'}>
                      {left === 0 ? 'ends today' : `${left} days left`}
                    </span>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </Status>
    </Card>
  );
}
