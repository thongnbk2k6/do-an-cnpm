import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useCategory, useCategories } from '../../Hooks/useCategory';
import { useAuth } from '../../context/AuthContext';
export default function HeaderComponent() {
  const [selectedCategory, showCategory] = useCategory();
  const { data: categories = [] } = useCategories();
  const { auth, logout } = useAuth();
  const [keyword, setKeyword] = useState('');
  const navigate = useNavigate();
  const choose = code => { showCategory(code); navigate('/'); };
  return <><header><div className="header-top"><div className="container"><div className="header-top-left"><span>Smart PC Builder · Cửa hàng linh kiện máy tính</span></div><div className="header-top-right"><Link to="/order">Theo dõi đơn hàng</Link></div></div></div>
    <div className="header-middle"><div className="container"><div className="header-middle-left"><Link to="/" className="pc-logo" onClick={() => showCategory('all')}>SMART<span>PC</span></Link></div>
      <div className="header-middle-center"><form className="form-search" onSubmit={e => { e.preventDefault(); showCategory('all'); navigate(`/?keyword=${encodeURIComponent(keyword.trim())}`); }}><input className="form-search-input" value={keyword} onChange={e => setKeyword(e.target.value)} placeholder="Tìm CPU, card đồ họa, RAM..."/><button className="filter-btn" type="submit">Tìm kiếm</button></form></div>
      <div className="header-middle-right"><ul className="header-middle-right-list"><li className="header-middle-right-item">{auth ? <div><span>Xin chào, {auth.user?.fullName}</span><br/><button className="plain-link" onClick={() => logout().catch(() => {})}>Đăng xuất</button></div> : <Link to="/auth?action=login">Đăng nhập / Đăng ký</Link>}</li>
      <li className="header-middle-right-item"><Link to="/cart"><i className="fa-solid fa-cart-shopping"/> Giỏ hàng</Link></li></ul></div></div></div></header>
    <nav className="header-bottom"><div className="container"><ul className="menu-list"><li className="menu-list-item"><button className={`menu-link ${selectedCategory === 'all' ? 'active' : ''}`} onClick={() => choose('all')}>Tất cả</button></li>
    {categories.map(cat => <li className="menu-list-item" key={cat.id}><button className={`menu-link ${selectedCategory === cat.code ? 'active' : ''}`} onClick={() => choose(cat.code)}>{cat.name}</button></li>)}
    <li className="menu-list-item"><Link className="menu-link" to="/order">Đơn hàng</Link></li>{['STAFF','OWNER'].includes(auth?.user?.role) && <li className="menu-list-item"><Link className="menu-link" to="/admin">Quản trị</Link></li>}</ul></div></nav></>;
}
