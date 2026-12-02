import { useEffect, useState } from 'react';
import { getOrderHistory } from '../api/showtimeApi';
import { useMovieContext } from '../context/MovieContext';

export default function OrdersPage() {
  const { navigateHome }=useMovieContext();
  const [orders,setOrders]=useState([]); const [error,setError]=useState('');
  useEffect(()=>{getOrderHistory().then(setOrders).catch(e=>setError(e.message));},[]);
  return <div className="booking-page-container"><div className="booking-top-nav"><button type="button" className="ces-back-btn" onClick={navigateHome}>← Back to Home</button></div><section className="booking-section-card"><h1>Order History</h1>{error&&<p className="registration-error" role="alert">{error}</p>}{orders.length===0&&!error&&<p>No previous bookings.</p>}{orders.map(order=><article key={order.bookingId} className="order-summary-card" style={{marginBottom:'16px'}}><h2>{order.movieTitle}</h2><p>{order.bookingNumber} · {new Date(order.showDateTime).toLocaleString()}</p><p>Seats: {order.seats.join(', ')}</p><p><strong>${order.total.toFixed(2)}</strong></p></article>)}</section></div>;
}
