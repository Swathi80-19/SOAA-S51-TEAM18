import { CircleCheck, Clock3, Ticket } from 'lucide-react';

export default function SeatAvailability({
  totalSeats = 0,
  availableSeats = 0,
  heldSeats = 0,
  bookedSeats = 0,
}) {
  const total = Number(totalSeats) || 0;
  const available = Number(availableSeats) || 0;
  const held = Number(heldSeats) || 0;
  const booked = Number(bookedSeats) || 0;
  const pctAvailable = total > 0 ? (available / total) * 100 : 0;
  const pctHeld = total > 0 ? (held / total) * 100 : 0;
  const pctBooked = total > 0 ? (booked / total) * 100 : 0;

  return (
    <div className="availability-panel">
      <div className="availability-heading">
        <div>
          <p className="availability-number">{available.toLocaleString('en-IN')}</p>
          <p className="availability-label">seats available now</p>
        </div>
        <span className="live-label"><i /> Live inventory</span>
      </div>
      <div className="availability-bar" aria-label={`${available} available, ${held} held, ${booked} booked`}>
        <i className="availability-bar__available" style={{ width: `${pctAvailable}%` }} />
        <i className="availability-bar__held" style={{ width: `${pctHeld}%` }} />
        <i className="availability-bar__booked" style={{ width: `${pctBooked}%` }} />
      </div>
      <div className="availability-stats">
        <span><CircleCheck size={14} /> {available.toLocaleString('en-IN')} free</span>
        <span><Clock3 size={14} /> {held.toLocaleString('en-IN')} held</span>
        <span><Ticket size={14} /> {booked.toLocaleString('en-IN')} booked</span>
      </div>
    </div>
  );
}
