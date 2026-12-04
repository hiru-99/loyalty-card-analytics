import { Link } from 'react-router-dom';
import { api } from '../../api.js';
import { useSession } from '../../App.jsx';
import { Card, Empty, Stat, Status, useLoad } from '../../components.jsx';
import { ColumnChart, RankChart } from '../../charts.jsx';
import { date, daysFromToday, money, monthLabel } from '../../format.js';

function DueChip({ nextExpectedOn }) {
  const d = daysFromToday(nextExpectedOn);
  if (d === null) return <span className="muted">—</span>;
  if (d < 0) return <span className="chip warn">Overdue {-d}d</span>;
  if (d <= 3) return <span className="chip accent">Due {d === 0 ? 'today' : `in ${d}d`}</span>;
  return <span>{date(nextExpectedOn)}</span>;
}

export default function Dashboard() {
  const { customer, customerId } = useSession();
  const insights = useLoad(() => (customerId ? api.insights(customerId) : Promise.resolve(null)), [customerId]);
  const offers = useLoad(() => (customerId ? api.offers(customerId) : Promise.resolve([])), [customerId]);

  if (!customer) return <Empty>No customers yet. Start the backend with seeding enabled.</Empty>;
  const d = insights.data;

  return (
    <>
      <div className="loyalty-card">
        <div>
          <div className="lc-label">Loyalty card</div>
          <div className="lc-number">{customer.cardNumber}</div>
          <div className="lc-name">{customer.fullName}</div>
        </div>
        <div className="lc-points">
          <div className="lc-label">Points</div>
          <div className="lc-points-value">{customer.pointsBalance.toLocaleString()}</div>
        </div>
      </div>

      {offers.data?.length > 0 && (
        <Link to="/me/offers" className="alert promo">
          <b>{offers.data.length} offer{offers.data.length > 1 ? 's' : ''}</b> on things you often buy, including{' '}
          <b>{offers.data[0].promotion.discountLabel}</b> on {offers.data[0].promotion.targetName}.
          <span className="promo-link">View offers</span>
        </Link>
      )}

      <Status loading={insights.loading} error={insights.error}>
        {d && (
          <>
            <div className="stats">
              <Stat label={`Visits (last ${d.summary.windowDays} days)`} value={d.summary.visits} />
              <Stat label="Shops every" value={d.summary.avgDaysBetweenVisits ? `~${d.summary.avgDaysBetweenVisits} days` : '—'} />
              <Stat label="Total spent" value={money(d.summary.totalSpent)} />
              <Stat label="Average basket" value={money(d.summary.avgBasket)} hint={`Last visit ${date(d.summary.lastVisit)}`} />
            </div>

            <Card title="Your regular buys" subtitle="What you buy most, how often, and when you'll probably need it again">
              {d.topProducts.length === 0 ? <Empty>No purchases yet.</Empty> : (
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Product</th><th>Brand</th><th className="num">Times bought</th>
                        <th className="num">Qty</th><th>Buys every</th><th>Last bought</th><th>Next expected</th>
                      </tr>
                    </thead>
                    <tbody>
                      {d.topProducts.map((p) => (
                        <tr key={p.productId}>
                          <td>{p.productName}<div className="muted small">{p.categoryName}</div></td>
                          <td>{p.brandName}</td>
                          <td className="num">{p.purchaseCount}</td>
                          <td className="num">{p.totalQuantity}</td>
                          <td>{p.avgIntervalDays ? `~${Math.round(p.avgIntervalDays)} days` : 'once'}</td>
                          <td>{date(p.lastPurchasedAt)}</td>
                          <td><DueChip nextExpectedOn={p.nextExpectedOn} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>

            <div className="grid-2">
              <Card title="Favourite brands" subtitle="By amount spent">
                {d.topBrands.length === 0 ? <Empty>No data</Empty> : (
                  <>
                    <RankChart data={d.topBrands} labelKey="brandName" valueKey="totalSpent" />
                    <div className="muted small">
                      {d.topBrands[0].brandName} is {d.topBrands[0].sharePercent}% of your branded spend.
                    </div>
                  </>
                )}
              </Card>
              <Card title="Monthly spend" subtitle="Last 6 months">
                <ColumnChart
                  data={d.monthlySpend.map((m) => ({ ...m, month: monthLabel(m.label), tipLabel: m.label }))}
                  xKey="month" yKey="amount" />
              </Card>
            </div>

            <Card title="Spend by category">
              {d.spendByCategory.length === 0 ? <Empty>No data</Empty> : (
                <RankChart data={d.spendByCategory} labelKey="label" valueKey="amount" />
              )}
            </Card>
          </>
        )}
      </Status>
    </>
  );
}
