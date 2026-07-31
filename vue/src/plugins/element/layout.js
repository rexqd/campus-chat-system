import Aside from 'element-ui/lib/aside'
import Container from 'element-ui/lib/container'
import Dropdown from 'element-ui/lib/dropdown'
import DropdownItem from 'element-ui/lib/dropdown-item'
import DropdownMenu from 'element-ui/lib/dropdown-menu'
import Main from 'element-ui/lib/main'
import Menu from 'element-ui/lib/menu'
import MenuItem from 'element-ui/lib/menu-item'
import MenuItemGroup from 'element-ui/lib/menu-item-group'
import Submenu from 'element-ui/lib/submenu'
import installElement from './install'
import 'element-ui/lib/theme-chalk/aside.css'
import 'element-ui/lib/theme-chalk/container.css'
import 'element-ui/lib/theme-chalk/dropdown.css'
import 'element-ui/lib/theme-chalk/dropdown-item.css'
import 'element-ui/lib/theme-chalk/dropdown-menu.css'
import 'element-ui/lib/theme-chalk/main.css'
import 'element-ui/lib/theme-chalk/menu.css'
import 'element-ui/lib/theme-chalk/menu-item.css'
import 'element-ui/lib/theme-chalk/menu-item-group.css'
import 'element-ui/lib/theme-chalk/submenu.css'

installElement([
  Aside, Container, Dropdown, DropdownItem, DropdownMenu, Main,
  Menu, MenuItem, MenuItemGroup, Submenu
])
