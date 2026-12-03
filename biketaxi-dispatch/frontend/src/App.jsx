import { useCallback, useEffect, useMemo, useState } from "react";
import api, { callApi, searchPlace } from "./api";
import MapPicker from "./MapPicker";

const initialPoint = [12.9716, 77.5946];
const formatMoney = (value) => `₹${Number(value || 0).toFixed(2)}`;

function App() {
  const [role, setRole] = useState("rider");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [riders, setRiders] = useState([]);
  const [captains, setCaptains] = useState([]);
  const [rides, setRides] = useState([]);
  const [dashboard, setDashboard] = useState(null);
  const [activeRider, setActiveRider] = useState(null);
  const [activeCaptain, setActiveCaptain] = useState(null);

  const refresh = useCallback(async () => {
    const [riderData, captainData, rideData, dashboardData] = await Promise.all([
      callApi(api.get("/riders")),
      callApi(api.get("/captains")),
      callApi(api.get("/admin/rides")),
      callApi(api.get("/admin/dashboard"))
    ]);
    setRiders(riderData);
    setCaptains(captainData);
    setRides(rideData);
    setDashboard(dashboardData);
    setActiveRider((current) => current && riderData.find((rider) => rider.id === current.id) || current);
    setActiveCaptain((current) => current && captainData.find((captain) => captain.id === current.id) || current);
  }, []);

  useEffect(() => {
    refresh().catch((reason) => setError(`Backend unavailable: ${reason.message}`));
  }, [refresh]);

  const notify = (text) => {
    setError("");
    setMessage(text);
    window.setTimeout(() => setMessage(""), 3500);
  };
  const fail = (reason) => {
    setMessage("");
    setError(reason.message || "Something went wrong");
  };
  const run = async (request, success) => {
    try {
      const result = await callApi(request);
      if (success) notify(success);
      await refresh();
      return result;
    } catch (reason) {
      fail(reason);
      return null;
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-5 px-5 py-5">
          <div className="flex items-center gap-3">
            <div className="brand-mark">R</div>
            <div>
              <p className="text-xl font-black tracking-tight">RideOn</p>
              <p className="text-xs text-slate-500">Bike taxi dispatch demo</p>
            </div>
          </div>
          <nav className="flex rounded-xl bg-slate-100 p-1">
            {["rider", "captain", "admin"].map((item) => (
              <button key={item} onClick={() => setRole(item)}
                className={`rounded-lg px-4 py-2 text-sm font-semibold capitalize transition ${role === item ? "bg-white text-slate-900 shadow-sm" : "text-slate-500 hover:text-slate-800"}`}>
                {item}
              </button>
            ))}
          </nav>
          <div className="hidden items-center gap-2 text-xs text-slate-500 sm:flex">
            <span className="h-2 w-2 rounded-full bg-emerald-500" /> Demo environment
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-5 py-8">
        {(message || error) && (
          <div className={`mb-5 rounded-xl px-4 py-3 text-sm ${error ? "bg-rose-50 text-rose-700" : "bg-emerald-50 text-emerald-800"}`}>
            {error || message}
          </div>
        )}
        {role === "rider" && <RiderDashboard {...{ riders, activeRider, setActiveRider, rides, run, refresh, notify, fail }} />}
        {role === "captain" && <CaptainDashboard {...{ captains, activeCaptain, setActiveCaptain, run, refresh, fail }} />}
        {role === "admin" && <AdminDashboard {...{ riders, captains, rides, dashboard, run, refresh, fail }} />}
      </main>
      <footer className="mx-auto max-w-7xl px-5 pb-8 text-xs text-slate-400">
        Academic demo · Map tiles © OpenStreetMap contributors · Fare routing via OSRM with straight-line fallback
      </footer>
    </div>
  );
}

function SectionTitle({ eyebrow, title, description, action }) {
  return (
    <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p className="mb-1 text-xs font-bold uppercase tracking-[0.18em] text-emerald-700">{eyebrow}</p>
        <h1 className="text-3xl font-black tracking-tight">{title}</h1>
        {description && <p className="mt-2 text-sm text-slate-500">{description}</p>}
      </div>
      {action}
    </div>
  );
}

function Card({ children, className = "" }) {
  return <section className={`rounded-2xl border border-slate-200 bg-white p-5 shadow-sm ${className}`}>{children}</section>;
}

function RiderDashboard({ riders, activeRider, setActiveRider, rides, run, refresh, notify, fail }) {
  const [form, setForm] = useState({ name: "", email: "", phone: "" });
  const [pickup, setPickup] = useState(initialPoint);
  const [destination, setDestination] = useState([12.9352, 77.6245]);
  const [selection, setSelection] = useState("");
  const [pickupName, setPickupName] = useState("Indiranagar");
  const [destinationName, setDestinationName] = useState("Koramangala");
  const [estimate, setEstimate] = useState(null);
  const [ride, setRide] = useState(null);

  useEffect(() => {
    if (!activeRider) return undefined;
    const loadHistory = () => callApi(api.get(`/rides/history?riderId=${activeRider.id}`))
      .then((items) => {
        if (ride) setRide(items.find((item) => item.id === ride.id) || ride);
      }).catch(fail);
    loadHistory();
    const timer = window.setInterval(loadHistory, 5000);
    return () => window.clearInterval(timer);
  }, [activeRider, ride?.id, fail]);

  const register = async (event) => {
    event.preventDefault();
    const rider = await run(api.post("/riders", form), "Rider account created.");
    if (rider) setActiveRider(rider);
  };

  const fare = async () => {
    const result = await run(api.post("/fares/estimate", {
      pickupLatitude: pickup[0], pickupLongitude: pickup[1],
      destinationLatitude: destination[0], destinationLongitude: destination[1]
    }));
    if (result) setEstimate(result);
  };

  const book = async () => {
    if (!activeRider) return fail(new Error("Register or select a rider first."));
    const result = await run(api.post("/rides", {
      riderId: activeRider.id, pickup: pickupName, destination: destinationName,
      pickupLatitude: pickup[0], pickupLongitude: pickup[1],
      destinationLatitude: destination[0], destinationLongitude: destination[1]
    }), "Ride request sent to nearby available captains.");
    if (result) {
      setRide(result);
      setEstimate(null);
    }
  };

  const locate = async (place, setter) => {
    try {
      const point = await searchPlace(place);
      setter([point.latitude, point.longitude]);
      notify(`Map pin updated for ${place}.`);
    } catch (reason) {
      fail(reason);
    }
  };

  const riderRides = activeRider ? rides.filter((item) => item.riderId === activeRider.id) : [];
  return (
    <>
      <SectionTitle eyebrow="Rider workspace" title="Where are you riding today?" description="Set your route, check a fare, and request a nearby captain." />
      <div className="grid gap-5 lg:grid-cols-[1.05fr_0.95fr]">
        <div className="space-y-5">
          {!activeRider ? (
            <Card>
              <h2 className="mb-4 text-lg font-bold">Create rider account</h2>
              <form className="grid gap-3 sm:grid-cols-2" onSubmit={register}>
                <input required placeholder="Full name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
                <input required type="email" placeholder="Email address" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
                <input required placeholder="Phone number" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
                <button className="primary-button">Create account</button>
              </form>
              {riders.length > 0 && <div className="mt-4 flex items-center gap-3 text-sm"><span className="text-slate-500">Or continue as</span>
                <select value="" onChange={(e) => setActiveRider(riders.find((r) => r.id === Number(e.target.value)))}><option value="">Choose rider</option>{riders.map((r) => <option key={r.id} value={r.id}>{r.name}</option>)}</select></div>}
            </Card>
          ) : (
            <Card className="flex items-center justify-between">
              <div><p className="text-xs font-bold uppercase tracking-wider text-slate-400">Signed in as</p><p className="mt-1 font-bold">{activeRider.name}</p><p className="text-sm text-slate-500">{activeRider.email}</p></div>
              <select value={activeRider.id} onChange={(e) => setActiveRider(riders.find((r) => r.id === Number(e.target.value)))}>{riders.map((r) => <option key={r.id} value={r.id}>{r.name}</option>)}</select>
            </Card>
          )}
          <Card>
            <div className="mb-4 flex items-center justify-between"><div><h2 className="text-lg font-bold">Your route</h2><p className="text-sm text-slate-500">Map clicks can set pickup or destination coordinates.</p></div>
              <button className="secondary-button" onClick={refresh}>Refresh</button></div>
            <div className="grid gap-3 sm:grid-cols-2">
              <label className="field-label">Pickup<input value={pickupName} onChange={(e) => setPickupName(e.target.value)} /></label>
              <label className="field-label">Destination<input value={destinationName} onChange={(e) => setDestinationName(e.target.value)} /></label>
            </div>
            <div className="my-3 flex flex-wrap gap-2">
              <button className="map-select" onClick={() => locate(pickupName, setPickup)}>Find pickup on map</button>
              <button className="map-select" onClick={() => locate(destinationName, setDestination)}>Find destination on map</button>
              <button className={`map-select ${selection === "pickup" ? "map-select-active" : ""}`} onClick={() => setSelection("pickup")}>Set pickup on map</button>
              <button className={`map-select ${selection === "destination" ? "map-select-active" : ""}`} onClick={() => setSelection("destination")}>Set destination on map</button>
            </div>
            <MapPicker pickup={pickup} destination={destination} selection={selection} onPick={(point) => {
              if (selection === "pickup") setPickup([point.lat, point.lng]);
              if (selection === "destination") setDestination([point.lat, point.lng]);
            }} />
            <div className="mt-4 flex flex-wrap gap-3">
              <button className="secondary-button" onClick={fare}>Estimate fare</button>
              <button disabled={!activeRider} className="primary-button" onClick={book}>Request bike taxi</button>
            </div>
            {estimate && <div className="mt-4 rounded-xl bg-emerald-50 p-4 text-sm">
              <div className="flex justify-between font-bold"><span>Estimated fare</span><span>{formatMoney(estimate.fare)}</span></div>
              <p className="mt-1 text-emerald-800">{estimate.distanceKm} km · {estimate.durationMinutes} min · Route: {estimate.routeSource}</p>
            </div>}
          </Card>
          {ride && <RideStatusCard ride={ride} />}
        </div>
        <Card>
          <div className="mb-4 flex items-center justify-between"><div><h2 className="text-lg font-bold">Ride history</h2><p className="text-sm text-slate-500">Status refreshes automatically.</p></div><span className="count-pill">{riderRides.length}</span></div>
          <div className="space-y-3">
            {riderRides.length === 0 && <p className="rounded-xl bg-slate-50 p-5 text-sm text-slate-500">Your trips will appear here after your first request.</p>}
            {riderRides.map((item) => <div key={item.id} className="rounded-xl border border-slate-100 p-4">
              <div className="flex items-center justify-between"><span className="font-bold">{item.pickup} → {item.destination}</span><StatusBadge status={item.status} /></div>
              <div className="mt-2 flex justify-between text-sm text-slate-500"><span>{item.captainName || "Finding a captain"}</span><span>{formatMoney(item.fare)}</span></div>
              {item.otp && item.status !== "COMPLETED" && <p className="mt-2 text-sm font-semibold text-emerald-700">Start OTP: {item.otp}</p>}
            </div>)}
          </div>
        </Card>
      </div>
    </>
  );
}

function RideStatusCard({ ride }) {
  const steps = ["SEARCHING", "ASSIGNED", "ARRIVED", "IN_PROGRESS", "COMPLETED"];
  return <Card>
    <div className="flex items-start justify-between"><div><p className="text-xs font-bold uppercase tracking-wider text-slate-400">Current ride · #{ride.id}</p><h2 className="mt-1 text-lg font-bold">{ride.pickup} → {ride.destination}</h2></div><StatusBadge status={ride.status} /></div>
    <div className="mt-5 grid grid-cols-5 gap-1">
      {steps.map((step, index) => <div key={step}><div className={`mb-2 h-1.5 rounded ${steps.indexOf(ride.status) >= index ? "bg-emerald-500" : "bg-slate-100"}`} /><p className="text-[9px] font-semibold text-slate-500">{step.replace("_", " ")}</p></div>)}
    </div>
    {ride.captainName && <p className="mt-4 text-sm text-slate-600">Captain: <span className="font-bold text-slate-900">{ride.captainName}</span></p>}
    {ride.otp && ride.status !== "COMPLETED" && <p className="mt-2 rounded-lg bg-emerald-50 p-3 text-sm font-bold text-emerald-800">Share start OTP: {ride.otp}</p>}
  </Card>;
}

function CaptainDashboard({ captains, activeCaptain, setActiveCaptain, run, refresh, fail }) {
  const [form, setForm] = useState({ name: "", phone: "", vehicleNumber: "" });
  const [offers, setOffers] = useState([]);
  const [earnings, setEarnings] = useState(null);
  const [location, setLocation] = useState(initialPoint);
  const [rideOtp, setRideOtp] = useState("");
  const [activeRide, setActiveRide] = useState(null);

  useEffect(() => {
    if (!activeCaptain) return undefined;
    const load = async () => {
      try {
        const [incoming, pay, currentRide] = await Promise.all([
          callApi(api.get(`/captains/${activeCaptain.id}/offers`)),
          callApi(api.get(`/captains/${activeCaptain.id}/earnings`)),
          callApi(api.get(`/captains/${activeCaptain.id}/rides/active`))
        ]);
        setOffers(incoming);
        setEarnings(pay);
        if (currentRide) setActiveRide(currentRide);
      } catch (reason) { fail(reason); }
    };
    load();
    const timer = window.setInterval(load, 4000);
    return () => window.clearInterval(timer);
  }, [activeCaptain, fail]);

  const register = async (event) => {
    event.preventDefault();
    const captain = await run(api.post("/captains", form), "Captain registered; waiting for admin approval.");
    if (captain) setActiveCaptain(captain);
  };
  const setAvailability = (availability) => run(api.put(`/captains/${activeCaptain.id}/availability`, { availability }), `Availability set to ${availability.toLowerCase()}.`);
  const sendLocation = () => run(api.post(`/captains/${activeCaptain.id}/location`, { latitude: location[0], longitude: location[1] }), "Captain location updated.");
  const accept = async (offer) => {
    const result = await run(api.post(`/rides/${offer.rideId}/accept`, { captainId: activeCaptain.id }), "Ride accepted.");
    if (result) setActiveRide(result);
  };
  const start = async () => {
    if (!activeRide) return;
    const result = await run(api.post(`/rides/${activeRide.id}/start`, { captainId: activeCaptain.id, otp: rideOtp }));
    if (result) setActiveRide(result);
  };
  const complete = async () => {
    if (!activeRide) return;
    const result = await run(api.post(`/rides/${activeRide.id}/complete`, { captainId: activeCaptain.id }), "Ride completed and earnings credited.");
    if (result) setActiveRide(result);
  };

  if (!activeCaptain) return <div className="grid gap-5 lg:grid-cols-2">
    <div><SectionTitle eyebrow="Captain workspace" title="Join the captain network" description="Register to receive ride offers after admin approval." />
      <Card><form className="grid gap-3" onSubmit={register}><input required placeholder="Full name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /><input required placeholder="Phone number" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /><input required placeholder="Vehicle / plate number" value={form.vehicleNumber} onChange={(e) => setForm({ ...form, vehicleNumber: e.target.value })} /><button className="primary-button">Register as captain</button></form></Card>
    </div>
    <Card><h2 className="mb-4 text-lg font-bold">Select existing captain</h2>
      {captains.length ? <div className="space-y-2">{captains.map((captain) => <button key={captain.id} onClick={() => setActiveCaptain(captain)} className="flex w-full items-center justify-between rounded-xl border border-slate-200 p-4 text-left hover:border-emerald-400"><span><span className="block font-bold">{captain.name}</span><span className="text-sm text-slate-500">{captain.vehicleNumber}</span></span><StatusBadge status={captain.status} /></button>)}</div> : <p className="text-sm text-slate-500">No captains registered yet.</p>}
    </Card>
  </div>;

  return <>
    <SectionTitle eyebrow="Captain workspace" title={`Ready to ride, ${activeCaptain.name}?`} description="Manage availability, location updates and incoming trip requests."
      action={<div className="flex flex-wrap gap-2"><select value={activeCaptain.id} onChange={(e) => setActiveCaptain(captains.find((c) => c.id === Number(e.target.value)))}>{captains.map((c) => <option key={c.id} value={c.id}>{c.name} · {c.vehicleNumber}</option>)}</select><button className="secondary-button" onClick={() => setActiveCaptain(null)}>Register another</button></div>} />
    <div className="grid gap-5 lg:grid-cols-[1fr_1fr]">
      <div className="space-y-5">
        <Card><div className="flex flex-wrap items-center justify-between gap-3"><div><p className="text-sm text-slate-500">Account status</p><div className="mt-1 flex items-center gap-2"><StatusBadge status={activeCaptain.status} /><StatusBadge status={activeCaptain.availability} /></div></div>
          <div className="flex gap-2"><button disabled={activeCaptain.status !== "APPROVED"} className="secondary-button" onClick={() => setAvailability("AVAILABLE")}>Go available</button><button disabled={activeCaptain.status !== "APPROVED"} className="secondary-button" onClick={() => setAvailability("OFFLINE")}>Go offline</button></div></div></Card>
        <Card><div className="mb-3"><h2 className="text-lg font-bold">Captain location</h2><p className="text-sm text-slate-500">Pick a point on the map to simulate movement.</p></div>
          <MapPicker pickup={location} destination={null} selection="captain location" onPick={(point) => setLocation([point.lat, point.lng])} />
          <button disabled={activeCaptain.status !== "APPROVED"} className="primary-button mt-4" onClick={sendLocation}>Update my location</button></Card>
        <Card><div className="flex items-center justify-between"><div><h2 className="text-lg font-bold">Earnings</h2><p className="text-sm text-slate-500">Settled ride transactions</p></div><strong className="text-xl">{formatMoney(earnings?.total)}</strong></div>
          <div className="mt-4 space-y-2">{earnings?.transactions.map((entry) => <div key={entry.id} className="flex justify-between border-t border-slate-100 pt-2 text-sm"><span>Ride #{entry.rideId}</span><span className="font-semibold">{formatMoney(entry.amount)}</span></div>)}</div></Card>
      </div>
      <div className="space-y-5">
        <Card><div className="mb-4 flex items-center justify-between"><div><h2 className="text-lg font-bold">Incoming offers</h2><p className="text-sm text-slate-500">Offer list refreshes every 4 seconds.</p></div><span className="count-pill">{offers.length}</span></div>
          <div className="space-y-3">{offers.length === 0 && <p className="rounded-xl bg-slate-50 p-5 text-sm text-slate-500">No ride offers yet. Set your location and go available.</p>}
            {offers.map((offer) => <div key={offer.id} className="rounded-xl border border-slate-200 p-4"><div className="flex justify-between font-bold"><span>{offer.pickup} → {offer.destination}</span><span>{formatMoney(offer.fare)}</span></div><p className="mt-1 text-xs text-slate-500">{offer.distanceKm} km · expires {new Date(offer.expiresAt).toLocaleTimeString()}</p><div className="mt-3 flex gap-2"><button className="primary-button" onClick={() => accept(offer)}>Accept ride</button><button className="secondary-button" onClick={() => run(api.post(`/rides/${offer.rideId}/reject`, { captainId: activeCaptain.id }), "Offer declined.")}>Decline</button></div></div>)}</div>
        </Card>
        {activeRide && <Card><div className="flex items-center justify-between"><h2 className="text-lg font-bold">Active ride #{activeRide.id}</h2><StatusBadge status={activeRide.status} /></div>
          <p className="mt-2 text-sm text-slate-500">{activeRide.pickup} → {activeRide.destination}</p>
          {activeRide.status === "ASSIGNED" && <button className="secondary-button mt-4" onClick={async () => { const r = await run(api.post(`/rides/${activeRide.id}/arrived`, { captainId: activeCaptain.id })); if (r) setActiveRide(r); }}>Mark arrived</button>}
          {(activeRide.status === "ASSIGNED" || activeRide.status === "ARRIVED") && <div className="mt-4 flex gap-2"><input maxLength="4" placeholder="Rider's 4-digit OTP" value={rideOtp} onChange={(e) => setRideOtp(e.target.value.replace(/\D/g, ""))} /><button className="primary-button" onClick={start}>Start ride</button></div>}
          {activeRide.status === "IN_PROGRESS" && <button className="primary-button mt-4" onClick={complete}>Complete ride</button>}
        </Card>}
      </div>
    </div>
  </>;
}

function AdminDashboard({ riders, captains, rides, dashboard, run, refresh, fail }) {
  const pending = useMemo(() => captains.filter((captain) => captain.status === "PENDING"), [captains]);
  const approve = (id, approved) => run(api.put(`/admin/captains/${id}/approve`, { approved }), approved ? "Captain approved." : "Captain rejected.");
  return <>
    <SectionTitle eyebrow="Admin console" title="Dispatch overview" description="Review captain applications and monitor platform activity."
      action={<button className="secondary-button" onClick={() => refresh().catch(fail)}>Refresh data</button>} />
    <div className="mb-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
      <Metric label="Riders" value={dashboard?.riders ?? "—"} />
      <Metric label="Captains" value={dashboard?.captains ?? "—"} />
      <Metric label="Pending approval" value={dashboard?.pendingCaptains ?? "—"} accent />
      <Metric label="Active rides" value={dashboard?.activeRides ?? "—"} />
      <Metric label="Total earnings" value={formatMoney(dashboard?.totalEarnings)} />
    </div>
    <div className="grid gap-5 lg:grid-cols-2">
      <Card><div className="mb-4 flex items-center justify-between"><h2 className="text-lg font-bold">Captain applications</h2><span className="count-pill">{pending.length} pending</span></div>
        <div className="space-y-3">{captains.length === 0 && <p className="text-sm text-slate-500">Captain registrations will show here.</p>}
          {captains.map((captain) => <div key={captain.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-100 p-3"><div><p className="font-bold">{captain.name}</p><p className="text-xs text-slate-500">{captain.phone} · {captain.vehicleNumber}</p></div>
            <div className="flex items-center gap-2"><StatusBadge status={captain.status} />{captain.status === "PENDING" && <><button className="small-action" onClick={() => approve(captain.id, true)}>Approve</button><button className="small-action text-rose-700" onClick={() => approve(captain.id, false)}>Reject</button></>}</div></div>)}</div>
      </Card>
      <Card><div className="mb-4 flex items-center justify-between"><h2 className="text-lg font-bold">Registered riders</h2><span className="count-pill">{riders.length}</span></div>
        <div className="max-h-80 space-y-3 overflow-auto">{riders.map((rider) => <div key={rider.id} className="flex items-center justify-between border-b border-slate-100 pb-3"><div><p className="font-semibold">{rider.name}</p><p className="text-xs text-slate-500">{rider.email}</p></div><span className="text-xs text-slate-500">{rider.phone}</span></div>)}{riders.length === 0 && <p className="text-sm text-slate-500">No riders registered.</p>}</div>
      </Card>
      <Card className="lg:col-span-2"><div className="mb-4 flex items-center justify-between"><h2 className="text-lg font-bold">All rides</h2><span className="count-pill">{rides.length} trips</span></div>
        <div className="overflow-x-auto"><table className="w-full min-w-[680px] text-left text-sm"><thead className="text-xs uppercase tracking-wider text-slate-400"><tr><th className="pb-3">Ride</th><th className="pb-3">Rider</th><th className="pb-3">Captain</th><th className="pb-3">Route</th><th className="pb-3">Fare</th><th className="pb-3">Status</th></tr></thead><tbody>{rides.map((ride) => <tr key={ride.id} className="border-t border-slate-100"><td className="py-3 font-semibold">#{ride.id}</td><td>{ride.riderName}</td><td>{ride.captainName || "—"}</td><td>{ride.pickup} → {ride.destination}</td><td>{formatMoney(ride.fare)}</td><td><StatusBadge status={ride.status} /></td></tr>)}</tbody></table>{rides.length === 0 && <p className="py-6 text-sm text-slate-500">No rides have been requested.</p>}</div>
      </Card>
    </div>
  </>;
}

function Metric({ label, value, accent }) {
  return <div className={`rounded-2xl border p-4 ${accent ? "border-amber-200 bg-amber-50" : "border-slate-200 bg-white"}`}><p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</p><p className="mt-2 text-2xl font-black">{value}</p></div>;
}

function StatusBadge({ status }) {
  const value = status || "UNKNOWN";
  const color = ({ APPROVED: "green", AVAILABLE: "green", COMPLETED: "green", IN_PROGRESS: "blue", ASSIGNED: "blue", ARRIVED: "blue", PENDING: "amber", SEARCHING: "amber", REQUESTED: "amber", BUSY: "blue", REJECTED: "rose", CANCELLED: "rose", OFFLINE: "slate" })[value] || "slate";
  return <span className={`badge badge-${color}`}>{value.replace("_", " ")}</span>;
}

export default App;
