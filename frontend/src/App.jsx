import { Route, Routes } from 'react-router-dom';
import Header from './components/Header.jsx';
import RequireRole from './RequireRole.jsx';
import Home from './pages/Home.jsx';
import RestaurantPage from './pages/RestaurantPage.jsx';
import CartPage from './pages/CartPage.jsx';
import Checkout from './pages/Checkout.jsx';
import Orders from './pages/Orders.jsx';
import OrderDetail from './pages/OrderDetail.jsx';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import RestaurantDashboard from './pages/RestaurantDashboard.jsx';
import DeliveryDashboard from './pages/DeliveryDashboard.jsx';
import AdminDashboard from './pages/AdminDashboard.jsx';
import { Empty } from './ui.jsx';
import { Link } from 'react-router-dom';

export default function App() {
  return (
    <>
      <Header />
      <main className="container">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/restaurants/:id" element={<RestaurantPage />} />
          <Route path="/cart" element={<CartPage />} />
          <Route path="/checkout" element={<RequireRole roles={['CUSTOMER']}><Checkout /></RequireRole>} />
          <Route path="/orders" element={<RequireRole roles={['CUSTOMER']}><Orders /></RequireRole>} />
          <Route path="/orders/:id" element={<RequireRole roles={['CUSTOMER']}><OrderDetail /></RequireRole>} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/restaurant" element={<RequireRole roles={['RESTAURANT']}><RestaurantDashboard /></RequireRole>} />
          <Route path="/delivery" element={<RequireRole roles={['DELIVERY']}><DeliveryDashboard /></RequireRole>} />
          <Route path="/admin" element={<RequireRole roles={['ADMIN']}><AdminDashboard /></RequireRole>} />
          <Route path="*" element={<Empty title="Page not found"><Link to="/">Back to restaurants</Link></Empty>} />
        </Routes>
      </main>
      <footer className="footer">
        <span>Plateful</span>
      </footer>
    </>
  );
}
