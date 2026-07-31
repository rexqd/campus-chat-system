import Button from 'element-ui/lib/button'
import Dialog from 'element-ui/lib/dialog'
import Form from 'element-ui/lib/form'
import FormItem from 'element-ui/lib/form-item'
import Input from 'element-ui/lib/input'
import Pagination from 'element-ui/lib/pagination'
import Popconfirm from 'element-ui/lib/popconfirm'
import Table from 'element-ui/lib/table'
import TableColumn from 'element-ui/lib/table-column'
import installElement from './install'
import 'element-ui/lib/theme-chalk/button.css'
import 'element-ui/lib/theme-chalk/dialog.css'
import 'element-ui/lib/theme-chalk/form.css'
import 'element-ui/lib/theme-chalk/form-item.css'
import 'element-ui/lib/theme-chalk/input.css'
import 'element-ui/lib/theme-chalk/pagination.css'
import 'element-ui/lib/theme-chalk/popconfirm.css'
import 'element-ui/lib/theme-chalk/table.css'
import 'element-ui/lib/theme-chalk/table-column.css'

installElement([
  Button, Dialog, Form, FormItem, Input, Pagination,
  Popconfirm, Table, TableColumn
])
